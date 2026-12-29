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
//! Geschichtetes Volumenelement mit 20 Knoten, wie `Lsolid20` in FiPPS²: in der Ebene 2x2 Gauß-Punkte,
//! über jede Einzelschicht die Simpson-Regel mit drei Punkten.

pub type Mat6 = [[f64; 6]; 6];

/// Lage der Knoten im Einheitswürfel, je Richtung -1, 0 oder 1
pub const NODES: [[i32; 3]; 20] = [
    [-1, -1, -1], [1, -1, -1], [1, 1, -1], [-1, 1, -1], [-1, -1, 1], [1, -1, 1], [1, 1, 1], [-1, 1, 1],
    [0, -1, -1], [1, 0, -1], [0, 1, -1], [-1, 0, -1], [0, -1, 1], [1, 0, 1], [0, 1, 1], [-1, 0, 1],
    [-1, -1, 0], [1, -1, 0], [1, 1, 0], [-1, 1, 0],
];

/// Koordinate der Gauß-Punkte
pub const GAUSS: f64 = 0.577_350_269_189_625_8;

/// Orthotroper Werkstoff in seinen Hauptachsen
pub struct Material {
    pub e: [f64; 3],
    /// nu12, nu13, nu23
    pub nu: [f64; 3],
    /// G12, G13, G23
    pub g: [f64; 3],
}

impl Material {
    /// Steifigkeit mit den Verzerrungen xx, yy, zz, yz, xz, xy; `None`, wenn der Werkstoff nicht möglich ist
    pub fn stiffness(&self) -> Option<Mat6> {
        let [e1, e2, e3] = self.e;
        let [n12, n13, n23] = self.nu;
        if !self.e.iter().chain(&self.g).all(|v| v.is_finite() && *v > 0.0) || !self.nu.iter().all(|v| v.is_finite()) {
            return None;
        }
        let (n21, n31, n32) = (n12 * e2 / e1, n13 * e3 / e1, n23 * e3 / e2);
        let div = 1.0 - n12 * n21 - n23 * n32 - n13 * n31 - 2.0 * n21 * n32 * n13;
        if div <= 1e-9 || n12 * n21 >= 1.0 || n13 * n31 >= 1.0 || n23 * n32 >= 1.0 {
            return None;
        }
        let mut c = [[0.0; 6]; 6];
        c[0][0] = e1 * (1.0 - n23 * n32) / div;
        c[1][1] = e2 * (1.0 - n13 * n31) / div;
        c[2][2] = e3 * (1.0 - n12 * n21) / div;
        c[0][1] = e1 * (n21 + n31 * n23) / div;
        c[0][2] = e1 * (n31 + n21 * n32) / div;
        c[1][2] = e2 * (n32 + n12 * n31) / div;
        c[1][0] = c[0][1];
        c[2][0] = c[0][2];
        c[2][1] = c[1][2];
        c[3][3] = self.g[2];
        c[4][4] = self.g[1];
        c[5][5] = self.g[0];
        Some(c)
    }
}

/// Dreht die Steifigkeit um die z-Achse; `angle` zählt in Grad von der x-Achse zur 1-Richtung
pub fn rotate(c: &Mat6, angle: f64) -> Mat6 {
    let (s, k) = angle.to_radians().sin_cos();
    // Verzerrungen im globalen System -> Hauptachsen
    let t: Mat6 = [
        [k * k, s * s, 0.0, 0.0, 0.0, s * k],
        [s * s, k * k, 0.0, 0.0, 0.0, -s * k],
        [0.0, 0.0, 1.0, 0.0, 0.0, 0.0],
        [0.0, 0.0, 0.0, k, -s, 0.0],
        [0.0, 0.0, 0.0, s, k, 0.0],
        [-2.0 * s * k, 2.0 * s * k, 0.0, 0.0, 0.0, k * k - s * s],
    ];
    let mut r = [[0.0; 6]; 6];
    for i in 0..6 {
        for j in 0..6 {
            r[i][j] = (0..6).map(|a| (0..6).map(|b| t[a][i] * c[a][b] * t[b][j]).sum::<f64>()).sum();
        }
    }
    r
}

/// Ebene Steifigkeit einer Schicht ohne Spannung in Dickenrichtung (xx, yy, xy)
pub fn plane_stress(c: &Mat6) -> [[f64; 3]; 3] {
    let m = [0, 1, 5];
    let mut q = [[0.0; 3]; 3];
    for i in 0..3 {
        for j in 0..3 {
            q[i][j] = c[m[i]][m[j]] - c[m[i]][2] * c[2][m[j]] / c[2][2];
        }
    }
    q
}

/// Einzelschicht mit Dicke, Steifigkeit und Vorspannung (xx, yy, xy), alles in globalen Richtungen
#[derive(Clone)]
pub struct Ply {
    pub t: f64,
    pub c: Mat6,
    pub prestress: [f64; 3],
}

/// Ableitungen der Ansatzfunktionen nach x, y, z an der Stelle `x` im Einheitswürfel
pub fn gradient(x: [f64; 3], h: [f64; 3]) -> [[f64; 3]; 20] {
    let mut g = [[0.0; 3]; 20];
    for (a, node) in NODES.iter().enumerate() {
        let n = node.map(f64::from);
        let f = |i: usize| if n[i] == 0.0 { 1.0 - x[i] * x[i] } else { 1.0 + x[i] * n[i] };
        let d = |i: usize| if n[i] == 0.0 { -2.0 * x[i] } else { n[i] };
        let corner = node.iter().all(|&v| v != 0);
        let s = x[0] * n[0] + x[1] * n[1] + x[2] * n[2] - 2.0;
        for i in 0..3 {
            let (j, k) = ((i + 1) % 3, (i + 2) % 3);
            let v = if corner { 0.125 * f(j) * f(k) * (d(i) * s + f(i) * n[i]) } else { 0.25 * d(i) * f(j) * f(k) };
            g[a][i] = v * 2.0 / h[i];
        }
    }
    g
}

/// Verzerrungen aus den 60 Knotenverschiebungen
pub fn strain(g: &[[f64; 3]; 20], u: &[f64; 60]) -> [f64; 6] {
    let mut e = [0.0; 6];
    for (a, [dx, dy, dz]) in g.iter().enumerate() {
        let (p, q, r) = (u[3 * a], u[3 * a + 1], u[3 * a + 2]);
        e[0] += dx * p;
        e[1] += dy * q;
        e[2] += dz * r;
        e[3] += dz * q + dy * r;
        e[4] += dz * p + dx * r;
        e[5] += dy * p + dx * q;
    }
    e
}

pub struct ElementMatrix {
    /// Steifigkeit, 60x60
    pub k: Vec<f64>,
    /// geometrische Steifigkeit aus der Vorspannung, je Knotenpaar 20x20
    pub g: Vec<f64>,
}

/// Quader mit den Kantenlängen `hx`, `hy` und den übereinander liegenden Schichten
pub fn element(hx: f64, hy: f64, plies: &[Ply]) -> ElementMatrix {
    let hz: f64 = plies.iter().map(|p| p.t).sum();
    let h = [hx, hy, hz];
    let mut k = vec![0.0; 3600];
    let mut kg = vec![0.0; 400];
    let mut bottom = -1.0;
    for ply in plies {
        let half = ply.t / hz;
        for (z, wz) in [(-1.0, 1.0 / 3.0), (0.0, 4.0 / 3.0), (1.0, 1.0 / 3.0)] {
            let zeta = bottom + half * (1.0 + z);
            let w = wz * half * hx * hy * hz / 8.0;
            for x in [-GAUSS, GAUSS] {
                for y in [-GAUSS, GAUSS] {
                    add_point(&mut k, &mut kg, &gradient([x, y, zeta], h), ply, w);
                }
            }
        }
        bottom += 2.0 * half;
    }
    ElementMatrix { k, g: kg }
}

fn add_point(k: &mut [f64], kg: &mut [f64], n: &[[f64; 3]; 20], ply: &Ply, w: f64) {
    let mut b = [[0.0; 60]; 6];
    for (a, [dx, dy, dz]) in n.iter().enumerate() {
        let i = 3 * a;
        b[0][i] = *dx;
        b[1][i + 1] = *dy;
        b[2][i + 2] = *dz;
        b[3][i + 1] = *dz;
        b[3][i + 2] = *dy;
        b[4][i] = *dz;
        b[4][i + 2] = *dx;
        b[5][i] = *dy;
        b[5][i + 1] = *dx;
    }
    for i in 0..60 {
        for r in 0..6 {
            let cb = w * (0..6).map(|s| ply.c[r][s] * b[s][i]).sum::<f64>();
            if cb != 0.0 {
                for (kij, bj) in k[i * 60..(i + 1) * 60].iter_mut().zip(&b[r]) {
                    *kij += cb * bj;
                }
            }
        }
    }
    let [sx, sy, sxy] = ply.prestress;
    if sx != 0.0 || sy != 0.0 || sxy != 0.0 {
        for (i, [ax, ay, _]) in n.iter().enumerate() {
            for (j, [bx, by, _]) in n.iter().enumerate() {
                kg[i * 20 + j] += w * (sx * ax * bx + sy * ay * by + sxy * (ax * by + ay * bx));
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn carbon() -> Material {
        Material { e: [140000.0, 9000.0, 9000.0], nu: [0.3, 0.3, 0.4], g: [5000.0, 5000.0, 3200.0] }
    }

    /// Einachsiger Zug je Hauptrichtung: E und Querkontraktion müssen wieder herauskommen.
    #[test]
    fn material_directions() {
        let m = carbon();
        let c = m.stiffness().unwrap();
        // Verzerrungen bei Zug mit 1 in Richtung 1, 2, 3
        let [e1, e2, e3] = m.e;
        let [n12, n13, n23] = m.nu;
        let cases = [
            [1.0 / e1, -n12 / e1, -n13 / e1],
            [-n12 / e1, 1.0 / e2, -n23 / e2],
            [-n13 / e1, -n23 / e2, 1.0 / e3],
        ];
        for (d, eps) in cases.iter().enumerate() {
            for i in 0..3 {
                let s: f64 = (0..3).map(|j| c[i][j] * eps[j]).sum();
                assert!((s - f64::from(i == d)).abs() < 1e-12, "Richtung {d}: {s}");
            }
        }
    }

    #[test]
    fn rejects_impossible_material() {
        assert!(Material { e: [1.0, 1.0, 1.0], nu: [0.6, 0.6, 0.6], g: [1.0; 3] }.stiffness().is_none());
        assert!(Material { e: [1.0, 1.0, 1.0], nu: [0.3; 3], g: [1.0, 0.0, 1.0] }.stiffness().is_none());
    }

    #[test]
    fn rotation_by_90_degrees_swaps_the_axes() {
        let c = carbon().stiffness().unwrap();
        let r = rotate(&c, 90.0);
        let m = [1, 0, 2, 4, 3, 5];
        for i in 0..6 {
            for j in 0..6 {
                assert!((r[i][j] - c[m[i]][m[j]]).abs() < 1e-6, "{i}{j}");
            }
        }
        // 45 Grad: Q11 aus der Laminattheorie
        let q = plane_stress(&c);
        let q45 = plane_stress(&rotate(&c, 45.0));
        assert!((q45[0][0] - (q[0][0] + q[1][1] + 2.0 * q[0][1] + 4.0 * q[2][2]) / 4.0).abs() < 1e-6);
        assert!((q45[0][2] - (q[0][0] - q[1][1]) / 4.0).abs() < 1e-6);
    }

    /// Ein gleichmäßiger Verzerrungszustand ergibt genau Energie = 1/2 eps C eps V, eine Starrkörperbewegung keine.
    #[test]
    fn element_energy() {
        let ply = |t: f64, a: f64| Ply { t, c: rotate(&carbon().stiffness().unwrap(), a), prestress: [0.0; 3] };
        let plies = [ply(0.2, 0.0), ply(0.3, 45.0), ply(0.1, 90.0)];
        let (hx, hy, hz) = (3.0, 2.0, 0.6);
        let k = element(hx, hy, &plies).k;
        let eps = [1e-3, -2e-3, 5e-4, 7e-4, -3e-4, 9e-4];
        let field = |x: f64, y: f64, z: f64| [eps[0] * x + eps[5] * y + eps[4] * z, eps[1] * y + eps[3] * z, eps[2] * z];
        let spin = |x: f64, y: f64, z: f64| [1.0 + 2.0 * y - z, 2.0 - 2.0 * x + 3.0 * z, 1.0 + x - 3.0 * y];
        let energy = |f: &dyn Fn(f64, f64, f64) -> [f64; 3]| {
            let mut u = [0.0; 60];
            for (a, n) in NODES.iter().enumerate() {
                let v = f(f64::from(n[0]) * hx / 2.0, f64::from(n[1]) * hy / 2.0, f64::from(n[2]) * hz / 2.0);
                u[3 * a..3 * a + 3].copy_from_slice(&v);
            }
            0.5 * (0..60).map(|i| u[i] * (0..60).map(|j| k[i * 60 + j] * u[j]).sum::<f64>()).sum::<f64>()
        };
        let exact: f64 = plies.iter().map(|p| 0.5 * p.t * hx * hy * (0..6).map(|i| eps[i] * (0..6).map(|j| p.c[i][j] * eps[j]).sum::<f64>()).sum::<f64>()).sum();
        assert!((energy(&field) / exact - 1.0).abs() < 1e-10);
        assert!(energy(&spin).abs() < 1e-6);
    }
}
