/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and
 *  numerical methods.
 *
 *  Further information can be found here:
 *  http://www.elamx.de
 *
 *  Copyright (C) 2026 Technische Universität Dresden - Andreas Hauffe
 *
 *  This file is part of eLamX².
 *
 *  eLamX² is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  eLamX² is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with eLamX².  If not, see <http://www.gnu.org/licenses/>.
 */
//! Sandwichplatte aus Volumenelementen: je Deckschicht eine Elementlage, dazwischen der Kern in mehreren Lagen.

use crate::element::{element, gradient, plane_stress, strain, ElementMatrix, Mat6, Ply, GAUSS, NODES};
use crate::solver::{buckling, dot, Factor, Matrix};
use crate::Error;
use rayon::prelude::*;
use std::time::Instant;

#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Edge {
    Free,
    /// Durchbiegung und Drehung um die Randnormale gesperrt, wie in den Plattenmodulen
    Simple,
    /// Durchbiegung und alle Drehungen gesperrt, Verschiebung in der Ebene frei
    Clamped,
}

/// Flächenlast auf der Ober- oder Unterseite, positiv in z-Richtung
pub struct Pressure {
    pub top: bool,
    pub x: [f64; 2],
    pub y: [f64; 2],
    pub value: f64,
}

pub struct Input {
    /// Netzlinien
    pub x: Vec<f64>,
    pub y: Vec<f64>,
    /// Elementlagen von unten nach oben, ihre Zahl ist gerade
    pub layers: Vec<Vec<Ply>>,
    /// Ränder x = min, x = max, y = min, y = max
    pub edges: [Edge; 4],
    pub pressures: Vec<Pressure>,
    /// n_x, n_y, n_xy
    pub membrane: [f64; 3],
    pub modes: usize,
    /// Streifen zum Knittern: in x periodisch, in y überall gleich
    pub strip: bool,
}

/// Verschiebungen der Unterseite, der Mitte und der Oberseite; je Netzpunkt u, v, w
pub type Surfaces = Vec<f64>;

#[derive(Default)]
pub struct Output {
    pub unknowns: usize,
    pub residual: f64,
    /// Aufbau, Zerlegung mit Lösung, Beulen in Sekunden
    pub times: [f64; 3],
    /// Gleichmäßige Verzerrung aus den Lasten in der Ebene
    pub strain: [f64; 3],
    pub displacement: Surfaces,
    /// Verzerrungen xx, yy, xy aus der Biegung: Deckschicht (unten, oben), Element x, y, Gauß-Punkt, unten/Mitte/oben
    pub face_strain: Vec<f64>,
    /// Spannungen zz, yz, xz: Kernlage, Element x, y, Gauß-Punkt, unten/Mitte/oben
    pub core_stress: Vec<f64>,
    pub eigenvalues: Vec<f64>,
    /// Eigenformen, größte Verschiebung 1
    pub modes: Vec<Surfaces>,
}

struct Mesh {
    nx: usize,
    ny: usize,
    nz: usize,
    /// Knotennummer je Gitterpunkt des doppelt feinen Gitters, -1 ohne Knoten
    id: Vec<i32>,
    nodes: Vec<[usize; 3]>,
    /// Gleichung je Freiheitsgrad, -1 gesperrt
    equation: Vec<i32>,
    unknowns: usize,
}

impl Mesh {
    fn new(nx: usize, ny: usize, nz: usize) -> Mesh {
        let mut m = Mesh { nx, ny, nz, id: vec![-1; (2 * nx + 1) * (2 * ny + 1) * (2 * nz + 1)], nodes: Vec::new(), equation: Vec::new(), unknowns: 0 };
        m.dissect(0, nx, 0, ny);
        m
    }

    fn at(&self, i: usize, j: usize, k: usize) -> usize {
        (i * (2 * self.ny + 1) + j) * (2 * self.nz + 1) + k
    }

    fn node(&self, i: usize, j: usize, k: usize) -> usize {
        self.id[self.at(i, j, k)] as usize
    }

    fn add_column(&mut self, i: usize, j: usize) {
        for k in 0..=2 * self.nz {
            if i % 2 + j % 2 + k % 2 <= 1 {
                let a = self.at(i, j, k);
                self.id[a] = self.nodes.len() as i32;
                self.nodes.push([i, j, k]);
            }
        }
    }

    /// Teilgebietszerlegung: erst beide Hälften nummerieren, zuletzt ihre Trennfläche. Das hält die Zerlegung klein.
    fn dissect(&mut self, x0: usize, x1: usize, y0: usize, y1: usize) {
        let (i0, i1) = (2 * x0 + usize::from(x0 > 0), 2 * x1 - usize::from(x1 < self.nx));
        let (j0, j1) = (2 * y0 + usize::from(y0 > 0), 2 * y1 - usize::from(y1 < self.ny));
        let (dx, dy) = (x1 - x0, y1 - y0);
        if dx <= 2 && dy <= 2 {
            for i in i0..=i1 {
                for j in j0..=j1 {
                    self.add_column(i, j);
                }
            }
        } else if dx >= dy {
            let m = (x0 + x1) / 2;
            self.dissect(x0, m, y0, y1);
            self.dissect(m, x1, y0, y1);
            for j in j0..=j1 {
                self.add_column(2 * m, j);
            }
        } else {
            let m = (y0 + y1) / 2;
            self.dissect(x0, x1, y0, m);
            self.dissect(x0, x1, m, y1);
            for i in i0..=i1 {
                self.add_column(i, 2 * m);
            }
        }
    }

    /// Lagerung und Kopplungen; Freiheitsgrade mit gemeinsamer Bewegung bekommen dieselbe Gleichung.
    fn support(&mut self, input: &Input) {
        let (nx2, ny2, mid) = (2 * self.nx, 2 * self.ny, 2 * (self.nz / 2));
        let mut master: Vec<i32> = (0..3 * self.nodes.len() as i32).collect();
        if input.strip {
            for (q, &[i, _, k]) in self.nodes.iter().enumerate() {
                let m = self.node(if i == nx2 { 0 } else { i }, 0, k);
                for d in 0..3 {
                    master[3 * q + d] = (3 * m + d) as i32;
                }
            }
            let m = self.node(0, 0, mid);
            for d in 0..3 {
                master[3 * m + d] = -1;
            }
        } else {
            for (q, &[i, j, _]) in self.nodes.iter().enumerate() {
                let m = self.node(i, j, mid);
                for (edge, normal, there) in [(input.edges[0], 0, i == 0), (input.edges[1], 0, i == nx2), (input.edges[2], 1, j == 0), (input.edges[3], 1, j == ny2)] {
                    if there && edge != Edge::Free {
                        master[3 * q + 2] = -1;
                        master[3 * q + 1 - normal] = (3 * m + 1 - normal) as i32;
                        if edge == Edge::Clamped {
                            master[3 * q + normal] = (3 * m + normal) as i32;
                        }
                    }
                }
            }
            // Starre Verschiebung und Drehung in der Ebene; hier wirken keine Lasten
            let center = self.node(2 * (self.nx / 2), 2 * (self.ny / 2), mid);
            let side = self.node(0, 2 * (self.ny / 2), mid);
            for dof in [3 * center, 3 * center + 1, 3 * side + 1] {
                master[dof] = -1;
            }
            if input.edges.iter().all(|e| *e == Edge::Free) {
                // Kräfte im Gleichgewicht: drei Punkte halten die Platte ohne Lagerkraft
                for (i, j) in [(0, 0), (nx2, 0), (0, ny2)] {
                    let q = self.node(i, j, mid);
                    master[3 * q + 2] = -1;
                }
            }
        }
        self.equation = vec![-1; master.len()];
        let mut n = 0;
        for dof in 0..master.len() {
            // Ein Bezugsknoten kann selbst gesperrt sein, weiter reicht die Kette nicht
            let m = if master[dof] < 0 { -1 } else { master[master[dof] as usize] };
            if m < 0 {
                continue;
            }
            if self.equation[m as usize] < 0 {
                self.equation[m as usize] = n;
                n += 1;
            }
            self.equation[dof] = self.equation[m as usize];
        }
        self.unknowns = n as usize;
    }

    fn element_nodes(&self, e: [usize; 3]) -> [usize; 20] {
        NODES.map(|n| {
            let p = |d: usize| (2 * e[d] as i64 + 1 + i64::from(n[d])) as usize;
            self.node(p(0), p(1), p(2))
        })
    }

    fn element_displacement(&self, e: [usize; 3], x: &[f64]) -> [f64; 60] {
        let mut u = [0.0; 60];
        for (a, q) in self.element_nodes(e).iter().enumerate() {
            for d in 0..3 {
                let eq = self.equation[3 * q + d];
                u[3 * a + d] = if eq < 0 { 0.0 } else { x[eq as usize] };
            }
        }
        u
    }

    /// Verschiebungen auf dem ganzen Gitter; in den Elementmitten liegt kein Knoten, dort gelten die Ansatzfunktionen.
    fn surfaces(&self, x: &[f64]) -> Surfaces {
        let (ni, nj) = (2 * self.nx + 1, 2 * self.ny + 1);
        let mut s = vec![0.0; 9 * ni * nj];
        for (level, k) in [0, 2 * (self.nz / 2), 2 * self.nz].into_iter().enumerate() {
            let value = |i: usize, j: usize, d: usize| {
                let eq = self.equation[3 * self.node(i, j, k) + d];
                if eq < 0 { 0.0 } else { x[eq as usize] }
            };
            for i in 0..ni {
                for j in 0..nj {
                    for d in 0..3 {
                        s[((level * ni + i) * nj + j) * 3 + d] = if i % 2 == 1 && j % 2 == 1 {
                            let corners = value(i - 1, j - 1, d) + value(i + 1, j - 1, d) + value(i - 1, j + 1, d) + value(i + 1, j + 1, d);
                            let sides = value(i - 1, j, d) + value(i + 1, j, d) + value(i, j - 1, d) + value(i, j + 1, d);
                            0.5 * sides - 0.25 * corners
                        } else {
                            value(i, j, d)
                        };
                    }
                }
            }
        }
        s
    }
}

/// Größenklassen gleicher Netzweiten: Elemente mit gleichen Maßen haben dieselbe Matrix
fn classes(lines: &[f64]) -> (Vec<f64>, Vec<usize>) {
    let mut sizes: Vec<f64> = Vec::new();
    let index = lines
        .windows(2)
        .map(|p| {
            let h = p[1] - p[0];
            sizes.iter().position(|s| (s / h - 1.0).abs() < 1e-9).unwrap_or_else(|| {
                sizes.push(h);
                sizes.len() - 1
            })
        })
        .collect();
    (sizes, index)
}

struct Model<'a> {
    input: &'a Input,
    mesh: Mesh,
    elements: Vec<ElementMatrix>,
    class_x: Vec<usize>,
    class_y: Vec<usize>,
    sizes_y: usize,
}

impl Model<'_> {
    fn element_matrix(&self, e: [usize; 3]) -> &ElementMatrix {
        &self.elements[(self.class_x[e[0]] * self.sizes_y + self.class_y[e[1]]) * self.mesh.nz + e[2]]
    }

    fn assemble(&self, with_prestress: bool) -> Matrix {
        let mesh = &self.mesh;
        let n = mesh.unknowns;
        // Freiheitsgrade je Gleichung
        let mut start = vec![0u32; n + 1];
        for eq in mesh.equation.iter().filter(|e| **e >= 0) {
            start[*eq as usize + 1] += 1;
        }
        for i in 0..n {
            start[i + 1] += start[i];
        }
        let mut fill = start.clone();
        let mut dofs = vec![0u32; start[n] as usize];
        for (dof, eq) in mesh.equation.iter().enumerate().filter(|(_, e)| **e >= 0) {
            dofs[fill[*eq as usize] as usize] = dof as u32;
            fill[*eq as usize] += 1;
        }
        let rows: Vec<Vec<(u32, f64, f64)>> = (0..n)
            .into_par_iter()
            .with_min_len(256)
            .map_init(
                || vec![u32::MAX; n],
                |place, row| {
                    let mut entries: Vec<(u32, f64, f64)> = Vec::with_capacity(256);
                    for dof in &dofs[start[row] as usize..start[row + 1] as usize] {
                        self.add_dof(row, *dof as usize, place, &mut entries);
                    }
                    entries.iter().for_each(|e| place[e.0 as usize] = u32::MAX);
                    entries.sort_unstable_by_key(|e| e.0);
                    entries
                },
            )
            .collect();
        let total: usize = rows.iter().map(Vec::len).sum();
        let mut a = Matrix { n, start: Vec::with_capacity(n + 1), column: Vec::with_capacity(total), k: Vec::with_capacity(total), g: Vec::new() };
        a.start.push(0);
        for row in &rows {
            a.column.extend(row.iter().map(|e| e.0));
            a.k.extend(row.iter().map(|e| e.1));
            if with_prestress {
                a.g.extend(row.iter().map(|e| e.2));
            }
            a.start.push(a.column.len() as u32);
        }
        a
    }

    /// Anteile aller Elemente an einem Freiheitsgrad
    fn add_dof(&self, row: usize, dof: usize, place: &mut [u32], entries: &mut Vec<(u32, f64, f64)>) {
        let mesh = &self.mesh;
        let p = mesh.nodes[dof / 3];
        let r = dof % 3;
        for (a, n) in NODES.iter().enumerate() {
            // Element, in dem der Knoten die Nummer a hat
            let o = [0, 1, 2].map(|d| p[d] as i64 - i64::from(n[d]) - 1);
            let count = [mesh.nx, mesh.ny, mesh.nz];
            if (0..3).any(|d| o[d] < 0 || o[d] % 2 != 0 || o[d] / 2 >= count[d] as i64) {
                continue;
            }
            let e = o.map(|v| (v / 2) as usize);
            let m = self.element_matrix(e);
            for (b, q) in mesh.element_nodes(e).iter().enumerate() {
                for c in 0..3 {
                    let column = mesh.equation[3 * q + c];
                    if column < row as i32 {
                        continue;
                    }
                    let i = if place[column as usize] == u32::MAX {
                        place[column as usize] = entries.len() as u32;
                        entries.push((column as u32, 0.0, 0.0));
                        entries.len() - 1
                    } else {
                        place[column as usize] as usize
                    };
                    entries[i].1 += m.k[(3 * a + r) * 60 + 3 * b + c];
                    // Wie in der Plattentheorie nur mit der Durchbiegung: Sonst beult die in der Ebene
                    // nur punktweise gehaltene Platte durch Drehen um die z-Achse
                    if r == 2 && c == 2 {
                        entries[i].2 += m.g[a * 20 + b];
                    }
                }
            }
        }
    }

    fn load(&self) -> Vec<f64> {
        let mesh = &self.mesh;
        let (x, y) = (&self.input.x, &self.input.y);
        let mut f = vec![0.0; mesh.unknowns];
        for load in &self.input.pressures {
            let layer = if load.top { mesh.nz - 1 } else { 0 };
            let side = if load.top { 1 } else { -1 };
            for i in 0..mesh.nx {
                for j in 0..mesh.ny {
                    let (cx, cy) = ((x[i] + x[i + 1]) / 2.0, (y[j] + y[j + 1]) / 2.0);
                    if cx < load.x[0] || cx > load.x[1] || cy < load.y[0] || cy > load.y[1] {
                        continue;
                    }
                    let force = load.value * (x[i + 1] - x[i]) * (y[j + 1] - y[j]);
                    for (n, q) in NODES.iter().zip(mesh.element_nodes([i, j, layer])).filter(|(n, _)| n[2] == side) {
                        let eq = mesh.equation[3 * q + 2];
                        if eq >= 0 {
                            f[eq as usize] += force * if n[0] != 0 && n[1] != 0 { -1.0 / 12.0 } else { 1.0 / 3.0 };
                        }
                    }
                }
            }
        }
        f
    }

    /// Verzerrungen (alle sechs) in den Gauß-Punkten einer Elementlage, unten, in der Mitte und oben
    fn strains(&self, layer: usize, x: &[f64]) -> Vec<[f64; 6]> {
        let mesh = &self.mesh;
        let hz: f64 = self.input.layers[layer].iter().map(|p| p.t).sum();
        (0..mesh.nx * mesh.ny)
            .into_par_iter()
            .flat_map_iter(|e| {
                let (i, j) = (e / mesh.ny, e % mesh.ny);
                let h = [self.input.x[i + 1] - self.input.x[i], self.input.y[j + 1] - self.input.y[j], hz];
                let u = mesh.element_displacement([i, j, layer], x);
                let mut points = Vec::with_capacity(12);
                for gx in [-GAUSS, GAUSS] {
                    for gy in [-GAUSS, GAUSS] {
                        for gz in [-1.0, 0.0, 1.0] {
                            points.push(strain(&gradient([gx, gy, gz], h), &u));
                        }
                    }
                }
                points
            })
            .collect()
    }
}

/// Gleichmäßige Verzerrung der Platte unter Lasten in der Ebene, sie greifen im elastischen Schwerpunkt an.
/// Der Rand bleibt dabei gerade, die Vorspannung jeder Schicht folgt daraus.
fn membrane(layers: &mut [Vec<Ply>], n: [f64; 3]) -> Result<[f64; 3], Error> {
    let mut a = [[0.0; 3]; 3];
    for ply in layers.iter().flatten() {
        let q = plane_stress(&ply.c);
        for i in 0..3 {
            for j in 0..3 {
                a[i][j] += q[i][j] * ply.t;
            }
        }
    }
    let minor = |i: usize, j: usize| {
        let (r, s) = ((i + 1) % 3, (i + 2) % 3);
        let (t, u) = ((j + 1) % 3, (j + 2) % 3);
        a[r][t] * a[s][u] - a[r][u] * a[s][t]
    };
    let det: f64 = (0..3).map(|j| a[0][j] * minor(0, j)).sum();
    if !(det > 0.0) {
        return Err(Error::Input);
    }
    let mut eps = [0.0; 3];
    for i in 0..3 {
        eps[i] = (0..3).map(|j| minor(j, i) * n[j]).sum::<f64>() / det;
    }
    for ply in layers.iter_mut().flatten() {
        let q = plane_stress(&ply.c);
        ply.prestress = [0, 1, 2].map(|i| (0..3).map(|j| q[i][j] * eps[j]).sum());
    }
    Ok(eps)
}

fn check(input: &Input) -> Result<(), Error> {
    let lines = |l: &[f64]| l.len() >= 2 && l.iter().all(|v| v.is_finite()) && l.windows(2).all(|p| p[1] > p[0]);
    let nz = input.layers.len();
    if !lines(&input.x) || !lines(&input.y) || nz < 4 || nz % 2 != 0 {
        return Err(Error::Input);
    }
    if input.layers.iter().any(|l| l.is_empty() || l.iter().any(|p| !(p.t > 0.0 && p.t.is_finite()))) {
        return Err(Error::Input);
    }
    if input.membrane.iter().chain(input.pressures.iter().map(|p| &p.value)).any(|v| !v.is_finite()) {
        return Err(Error::Input);
    }
    let supported = input.edges.iter().filter(|e| **e != Edge::Free).count();
    if !input.strip && supported == 1 && !input.edges.contains(&Edge::Clamped) {
        // Die Platte klappt um ihren einzigen gelenkigen Rand
        return Err(Error::Singular);
    }
    Ok(())
}

pub fn solve(mut input: Input, cancelled: &dyn Fn() -> bool) -> Result<Output, Error> {
    check(&input)?;
    let time = Instant::now();
    let mut out = Output { strain: membrane(&mut input.layers, input.membrane)?, ..Output::default() };
    let prestressed = input.modes > 0 && input.membrane.iter().any(|v| *v != 0.0);
    let (hx, class_x) = classes(&input.x);
    let (hy, class_y) = classes(&input.y);
    let mut kinds: Vec<(f64, f64, usize)> = Vec::new();
    for x in &hx {
        for y in &hy {
            kinds.extend((0..input.layers.len()).map(|l| (*x, *y, l)));
        }
    }
    let elements = kinds.par_iter().map(|(x, y, l)| element(*x, *y, &input.layers[*l])).collect();
    let mut mesh = Mesh::new(input.x.len() - 1, input.y.len() - 1, input.layers.len());
    mesh.support(&input);
    let model = Model { input: &input, mesh, elements, class_x, class_y, sizes_y: hy.len() };
    if cancelled() {
        return Err(Error::Cancelled);
    }
    let a = model.assemble(prestressed);
    out.unknowns = a.n;
    out.times[0] = time.elapsed().as_secs_f64();
    if cancelled() {
        return Err(Error::Cancelled);
    }

    let time = Instant::now();
    let factor = Factor::new(&a, !input.strip)?;
    if cancelled() {
        return Err(Error::Cancelled);
    }
    if !input.strip {
        let f = model.load();
        let x = factor.solve(&f);
        let size = dot(&f, &f);
        if size > 0.0 {
            let r = a.multiply(&a.k, &x);
            out.residual = (r.iter().zip(&f).map(|(a, b)| (a - b).powi(2)).sum::<f64>() / size).sqrt();
            if !(out.residual < 1e-5) {
                return Err(Error::Singular);
            }
        }
        results(&model, &x, &mut out);
    }
    out.times[1] = time.elapsed().as_secs_f64();

    let time = Instant::now();
    if prestressed {
        for (value, x) in buckling(&a, &factor, input.modes, cancelled)? {
            let mut mode = model.mesh.surfaces(&x);
            let largest = mode.iter().fold(0f64, |m, v| if v.abs() > m.abs() { *v } else { m });
            mode.iter_mut().for_each(|v| *v /= largest);
            out.eigenvalues.push(value);
            out.modes.push(mode);
        }
    }
    out.times[2] = time.elapsed().as_secs_f64();
    Ok(out)
}

fn results(model: &Model, x: &[f64], out: &mut Output) {
    out.displacement = model.mesh.surfaces(x);
    let nz = model.mesh.nz;
    for layer in [0, nz - 1] {
        out.face_strain.extend(model.strains(layer, x).iter().flat_map(|e| [e[0], e[1], e[5]]));
    }
    for layer in 1..nz - 1 {
        let c: &Mat6 = &model.input.layers[layer][0].c;
        out.core_stress.extend(model.strains(layer, x).iter().flat_map(|e| [2, 3, 4].map(|i| (0..6).map(|j| c[i][j] * e[j]).sum::<f64>())));
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::element::{rotate, Material};
    use std::f64::consts::PI;

    const A: f64 = 500.0;
    const B: f64 = 300.0;
    const EF: f64 = 70000.0;
    const TC: f64 = 20.0;

    fn iso(e: f64) -> Mat6 {
        let g = e / 2.6;
        Material { e: [e; 3], nu: [0.3; 3], g: [g; 3] }.stiffness().unwrap()
    }

    fn lines(l: f64, n: usize) -> Vec<f64> {
        (0..=n).map(|i| l * i as f64 / n as f64).collect()
    }

    fn sandwich(face: Vec<Ply>, core: f64, tc: f64, n: usize) -> Vec<Vec<Ply>> {
        let mut top = face.clone();
        top.reverse();
        let mut l = vec![face];
        l.extend((0..n).map(|_| vec![Ply { t: tc / n as f64, c: iso(core), prestress: [0.0; 3] }]));
        l.push(top);
        l
    }

    fn face(t: f64) -> Vec<Ply> {
        vec![Ply { t, c: iso(EF), prestress: [0.0; 3] }]
    }

    fn plate(layers: Vec<Vec<Ply>>, nx: usize, ny: usize) -> Input {
        Input { x: lines(A, nx), y: lines(B, ny), layers, edges: [Edge::Simple; 4], pressures: vec![], membrane: [0.0; 3], modes: 0, strip: false }
    }

    fn pressure(value: f64) -> Vec<Pressure> {
        vec![Pressure { top: true, x: [-1e9, 1e9], y: [-1e9, 1e9], value }]
    }

    fn run(input: Input) -> Output {
        solve(input, &|| false).unwrap()
    }

    fn deflection(out: &Output, nx: usize, ny: usize, level: usize) -> f64 {
        let (ni, nj) = (2 * nx + 1, 2 * ny + 1);
        out.displacement[((level * ni + nx) * nj + ny) * 3 + 2]
    }

    /// Biegesteifigkeit ohne und mit Eigenanteil der Deckschichten, Schubsteifigkeit (gleiche Deckschichten)
    fn stiffness(tf: f64, core: f64, tc: f64) -> (f64, f64, f64) {
        let (d, m) = (tc + tf, 1.0 - 0.09);
        (EF * tf * d * d / 2.0 / m + core * tc.powi(3) / 12.0 / m, EF * tf.powi(3) / 6.0 / m, core / 2.6 * d * d / tc)
    }

    /// Schubweiche Platte nach Navier
    fn navier(tf: f64, core: f64, tc: f64, p: f64) -> (f64, f64) {
        let (d, df, s) = stiffness(tf, core, tc);
        let (mut w, mut n) = (0.0, f64::MAX);
        for i in 1..200 {
            for j in 1..200 {
                let (fi, fj) = (f64::from(i), f64::from(j));
                let l = PI * PI * (fi * fi / A / A + fj * fj / B / B);
                let k = 1.0 / (1.0 / (d * l * l) + 1.0 / (s * l)) + df * l * l;
                if i % 2 == 1 && j % 2 == 1 {
                    w += 16.0 * p / (PI * PI * fi * fj) / k * (fi * PI / 2.0).sin() * (fj * PI / 2.0).sin();
                }
                n = n.min(k / (fi * PI / A).powi(2));
            }
        }
        (w, n)
    }

    #[test]
    fn simply_supported_plate() {
        for core in [100.0, 1000.0] {
            let mut input = plate(sandwich(face(1.0), core, TC, 2), 20, 12);
            input.pressures = pressure(0.01);
            input.membrane = [-1.0, 0.0, 0.0];
            input.modes = 2;
            let out = run(input);
            let (w, n) = navier(1.0, core, TC, 0.01);
            assert!((deflection(&out, 20, 12, 1) / w - 1.0).abs() < 0.01, "{} {w}", deflection(&out, 20, 12, 1));
            assert!((out.eigenvalues[0] / n - 1.0).abs() < 0.03, "{} {n}", out.eigenvalues[0]);
            assert!(out.eigenvalues[1] >= out.eigenvalues[0]);
            assert!(out.modes[0].iter().all(|v| v.abs() <= 1.0 + 1e-12));
        }
    }

    #[test]
    fn finer_mesh_changes_little() {
        let mut values = Vec::new();
        for (nx, ny, nz) in [(16, 10, 2), (30, 20, 4)] {
            let mut input = plate(sandwich(face(1.0), 100.0, TC, nz), nx, ny);
            input.edges = [Edge::Clamped; 4];
            input.pressures = pressure(0.01);
            let out = run(input);
            values.push(deflection(&out, nx, ny, 1));
        }
        assert!((values[0] / values[1] - 1.0).abs() < 0.01, "{values:?}");
    }

    /// Druckfeld und Unterseite: gleiche Last, gleiche Richtung
    #[test]
    fn pressure_on_both_sides() {
        let mut values = Vec::new();
        for top in [true, false] {
            let mut input = plate(sandwich(face(1.0), 100.0, TC, 2), 10, 6);
            input.pressures = vec![Pressure { top, x: [100.0, 300.0], y: [0.0, B], value: -0.01 }];
            values.push(deflection(&run(input), 10, 6, 1));
        }
        assert!(values[0] < 0.0 && (values[0] / values[1] - 1.0).abs() < 1e-3, "{values:?}");
    }

    /// Vierseitig freier Balken unter Kräften im Gleichgewicht gegen die Balkentheorie mit Schub
    #[test]
    fn three_point_bending() {
        let (l, b, c) = (400.0f64, 60.0, 4.0);
        let force = 100.0;
        let mut x = vec![0.0, 18.0, 22.0];
        x.extend((1..12).map(|i| 22.0 + 196.0 * f64::from(i) / 12.0));
        x.extend([218.0, 222.0]);
        x.extend((1..12).map(|i| 222.0 + 196.0 * f64::from(i) / 12.0));
        x.extend([418.0, 422.0, 440.0]);
        let strip = |center: f64, top: bool, f: f64| Pressure { top, x: [center - c / 2.0, center + c / 2.0], y: [0.0, b], value: f / (b * c) };
        let mut input = plate(sandwich(face(1.0), 100.0, TC, 4), 1, 1);
        input.x = x.clone();
        input.y = lines(b, 4);
        input.edges = [Edge::Free; 4];
        input.pressures = vec![strip(220.0, true, -force), strip(20.0, false, force / 2.0), strip(420.0, false, force / 2.0)];
        let out = run(input);
        let nj = 9;
        // Mittelfläche, damit die örtliche Eindrückung nicht zählt
        let w = |at: f64| {
            let e = (0..x.len() - 1).find(|e| ((x[*e] + x[e + 1]) / 2.0 - at).abs() < 1e-9).unwrap();
            out.displacement[(((2 * x.len() - 1) + 2 * e + 1) * nj + nj / 2) * 3 + 2]
        };
        let bend = w(220.0) - (w(20.0) + w(420.0)) / 2.0;
        let d = EF * (21.0f64.powi(2) / 2.0 + 1.0 / 6.0) + 100.0 * TC.powi(3) / 12.0;
        let s = 100.0 / 2.6 * 21.0 * 21.0 / TC;
        let theory = -(force / b) * (l.powi(3) / 48.0 / d + l / 4.0 / s);
        assert!((bend / theory - 1.0).abs() < 0.04, "{bend} {theory}");
        // Kernschub in der Mitte zwischen Last und Auflager: Q / d
        let ny = 4;
        let e = 2 + 6;
        let q = ((1 * (x.len() - 1) + e) * ny + 2) * 4 * 3 * 3 + 3 * 1 + 2;
        assert!((out.core_stress[q].abs() / (force / 2.0 / b / 21.0) - 1.0).abs() < 0.03, "{}", out.core_stress[q]);
    }

    /// Winkel in den Deckschichten: Platte mit sehr steifem Kern gegen die klassische Laminattheorie (Kreuzverbund, Navier)
    #[test]
    fn layered_faces_match_laminate_theory() {
        let m = Material { e: [140000.0, 9000.0, 9000.0], nu: [0.3, 0.3, 0.4], g: [5000.0, 5000.0, 3200.0] }.stiffness().unwrap();
        let ply = |t: f64, a: f64| Ply { t, c: rotate(&m, a), prestress: [0.0; 3] };
        // Laminat (90/0/Kern/0/90), alles aus demselben Werkstoff, dünn gegen die Länge
        let bottom = vec![ply(0.25, 90.0), ply(0.5, 0.0)];
        let mut top = bottom.clone();
        top.reverse();
        let mut layers = vec![bottom];
        layers.extend([vec![ply(0.5, 90.0)], vec![ply(0.5, 90.0)]]);
        layers.push(top);
        let (mut dm, mut z) = ([[0.0; 3]; 3], -1.25);
        for p in layers.iter().flatten() {
            let q = plane_stress(&p.c);
            for i in 0..3 {
                for j in 0..3 {
                    dm[i][j] += q[i][j] * ((z + p.t).powi(3) - f64::powi(z, 3)) / 3.0;
                }
            }
            z += p.t;
        }
        let mut input = plate(layers, 20, 12);
        input.pressures = pressure(0.001);
        let out = run(input);
        let mut w = 0.0;
        for i in (1..100).step_by(2) {
            for j in (1..100).step_by(2) {
                let (x, y) = (f64::from(i) * PI / A, f64::from(j) * PI / B);
                let k = dm[0][0] * x.powi(4) + 2.0 * (dm[0][1] + 2.0 * dm[2][2]) * x * x * y * y + dm[1][1] * y.powi(4);
                w += 0.016 / (PI * PI * f64::from(i * j)) / k * (f64::from(i) * PI / 2.0).sin() * (f64::from(j) * PI / 2.0).sin();
            }
        }
        assert!((deflection(&out, 20, 12, 1) / w - 1.0).abs() < 0.01, "{} {w}", deflection(&out, 20, 12, 1));
    }

    /// Streifen gegen die Lösung für eine Deckschicht auf einem dicken isotropen Kern
    #[test]
    fn wrinkling_of_a_strip() {
        let (tf, ec, tc) = (0.5, 50.0, 60.0);
        let df = EF * f64::powi(tf, 3) / 12.0 / 0.91;
        // Halbraum im ebenen Verzerrungszustand, dessen Rand die Deckschicht in x festhält: Bettung c * k
        let c = 4.0 * (ec / 2.6) * 0.7 / (3.0 - 4.0 * 0.3);
        let k = (c / 2.0 / df).cbrt();
        // Beide Deckschichten und der Lastanteil des Kerns
        let expected = 2.0 * 3.0 * df * k * k * (1.0 + ec * tc / (2.0 * EF * tf));
        let mut core = Vec::new();
        for t in [2.0, 4.0, 8.0, 16.0, 16.0, 8.0, 4.0, 2.0] {
            core.push(vec![Ply { t: t * tc / 60.0, c: iso(ec), prestress: [0.0; 3] }]);
        }
        let mut layers = vec![face(tf)];
        layers.append(&mut core);
        layers.push(face(tf));
        let length = 6.0 * 2.0 * PI / k;
        let out = run(Input { x: lines(length, 60), y: vec![0.0, length / 60.0], layers, edges: [Edge::Free; 4], pressures: vec![], membrane: [-1.0, 0.0, 0.0], modes: 1, strip: true });
        assert!((out.eigenvalues[0] / expected - 1.0).abs() < 0.03, "{} {expected}", out.eigenvalues[0]);
    }

    #[test]
    fn unsupported_plates_are_refused() {
        let mut input = plate(sandwich(face(1.0), 100.0, TC, 2), 4, 4);
        input.edges = [Edge::Simple, Edge::Free, Edge::Free, Edge::Free];
        assert!(matches!(solve(input, &|| false), Err(Error::Singular)));
        let input = plate(sandwich(face(1.0), 100.0, TC, 3), 4, 4);
        assert!(matches!(solve(input, &|| false), Err(Error::Input)));
        let input = plate(sandwich(face(1.0), 100.0, TC, 2), 4, 4);
        assert!(matches!(solve(input, &|| true), Err(Error::Cancelled)));
    }

    /// Lasten in der Ebene: Kräftegleichgewicht der Schichten
    #[test]
    fn membrane_strain() {
        let mut layers = sandwich(face(1.0), 100.0, TC, 2);
        let n = [-10.0, 4.0, 3.0];
        let eps = membrane(&mut layers, n).unwrap();
        for i in 0..3 {
            let sum: f64 = layers.iter().flatten().map(|p| p.prestress[i] * p.t).sum();
            assert!((sum - n[i]).abs() < 1e-9);
        }
        assert!(eps[0] < 0.0 && eps[1] > 0.0);
    }
}
