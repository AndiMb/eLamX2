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
//! Dünn besetzte Matrizen, Cholesky-Zerlegung und Eigenwerte.

use crate::Error;
use faer::dyn_stack::{MemBuffer, MemStack};
use faer::perm::PermRef;
use faer::sparse::linalg::cholesky as ch;
use faer::sparse::{SparseColMatRef, SymbolicSparseColMatRef};
use faer::{Conj, Mat, MatMut, Par, Side};
use rayon::prelude::*;

/// Obere Hälfte einer symmetrischen Matrix, zeilenweise. Das ist zugleich die untere Hälfte, spaltenweise.
pub struct Matrix {
    pub n: usize,
    pub start: Vec<u32>,
    pub column: Vec<u32>,
    /// Steifigkeit
    pub k: Vec<f64>,
    /// geometrische Steifigkeit, leer ohne Vorspannung
    pub g: Vec<f64>,
}

impl Matrix {
    /// Produkt mit einer der beiden Wertelisten
    pub fn multiply(&self, values: &[f64], x: &[f64]) -> Vec<f64> {
        let parts = rayon::current_num_threads();
        let size = self.n.div_ceil(parts).max(1);
        (0..parts)
            .into_par_iter()
            .map(|p| {
                let mut y = vec![0.0; self.n];
                for i in (p * size).min(self.n)..((p + 1) * size).min(self.n) {
                    let mut s = 0.0;
                    for q in self.start[i] as usize..self.start[i + 1] as usize {
                        let j = self.column[q] as usize;
                        s += values[q] * x[j];
                        if j != i {
                            y[j] += values[q] * x[i];
                        }
                    }
                    y[i] += s;
                }
                y
            })
            .reduce(|| vec![0.0; self.n], |mut a, b| {
                a.iter_mut().zip(&b).for_each(|(a, b)| *a += b);
                a
            })
    }
}

pub fn dot(a: &[f64], b: &[f64]) -> f64 {
    a.par_iter().zip(b).with_min_len(4096).map(|(a, b)| a * b).sum()
}

/// Zerlegte Steifigkeit
pub struct Factor {
    symbolic: ch::SymbolicCholesky<u32>,
    values: Vec<f64>,
}

impl Factor {
    /// `ordered`: Die Unbekannten sind schon günstig nummeriert.
    pub fn new(a: &Matrix, ordered: bool) -> Result<Factor, Error> {
        let pattern = SymbolicSparseColMatRef::new_checked(a.n, a.n, &a.start, None, &a.column);
        let identity: Vec<u32> = (0..a.n as u32).collect();
        let order = if ordered { ch::SymmetricOrdering::Custom(PermRef::new_checked(&identity, &identity, a.n)) } else { ch::SymmetricOrdering::Amd };
        let symbolic = ch::factorize_symbolic_cholesky(pattern, Side::Lower, order, Default::default()).map_err(|_| Error::Memory)?;
        let mut values = Vec::new();
        values.try_reserve_exact(symbolic.len_val()).map_err(|_| Error::Memory)?;
        values.resize(symbolic.len_val(), 0.0);
        let par = Par::rayon(0);
        let mut scratch = MemBuffer::try_new(symbolic.factorize_numeric_llt_scratch::<f64>(par, Default::default())).map_err(|_| Error::Memory)?;
        symbolic
            .factorize_numeric_llt(&mut values, SparseColMatRef::new(pattern, &a.k), Side::Lower, Default::default(), par, MemStack::new(&mut scratch), Default::default())
            .map_err(|_| Error::Singular)?;
        Ok(Factor { symbolic, values })
    }

    pub fn solve(&self, b: &[f64]) -> Vec<f64> {
        let mut x = b.to_vec();
        let n = x.len();
        let par = Par::rayon(0);
        let mut scratch = MemBuffer::new(self.symbolic.solve_in_place_scratch::<f64>(1, par));
        ch::LltRef::new(&self.symbolic, &self.values).solve_in_place_with_conj(Conj::No, MatMut::from_column_major_slice_mut(&mut x, n, 1), par, MemStack::new(&mut scratch));
        x
    }
}

const MAX_STEPS: usize = 250;
const TOLERANCE: f64 = 1e-5;

/// Kleinste positive Beulwerte von (K + lambda G) x = 0 mit ihren Eigenformen, höchstens `count`.
/// Lanczos-Verfahren im Skalarprodukt von K für 1/lambda.
pub fn buckling(a: &Matrix, factor: &Factor, count: usize, cancelled: &dyn Fn() -> bool) -> Result<Vec<(f64, Vec<f64>)>, Error> {
    let negative: Vec<f64> = a.g.iter().map(|v| -v).collect();
    let (mut alpha, mut beta): (Vec<f64>, Vec<f64>) = Default::default();
    // Basis q und dazu p = K q
    let (mut q, mut p): (Vec<Vec<f64>>, Vec<Vec<f64>>) = Default::default();
    let start: Vec<f64> = (0..a.n).map(|i| ((i * 7919 % 1013) as f64) - 506.0).collect();
    let mut r = a.multiply(&negative, &start);
    let mut w = factor.solve(&r);
    let mut norm = dot(&w, &r).max(0.0).sqrt();
    if norm == 0.0 {
        return Ok(Vec::new());
    }
    let limit = MAX_STEPS.min(a.n);
    for step in 1..=limit {
        if cancelled() {
            return Err(Error::Cancelled);
        }
        w.iter_mut().for_each(|v| *v /= norm);
        r.iter_mut().for_each(|v| *v /= norm);
        q.push(w);
        p.push(r);
        r = a.multiply(&negative, &q[step - 1]);
        alpha.push(dot(&r, &q[step - 1]));
        // Zweimal gegen die ganze Basis: sonst tauchen Eigenwerte mehrfach auf
        for _ in 0..2 {
            for (qk, pk) in q.iter().zip(&p) {
                let c = dot(&r, qk);
                r.par_iter_mut().zip(pk).with_min_len(4096).for_each(|(r, p)| *r -= c * p);
            }
        }
        w = factor.solve(&r);
        norm = dot(&w, &r).max(0.0).sqrt();
        let scale = alpha.iter().chain(&beta).fold(0f64, |m, v| m.max(v.abs()));
        let exhausted = norm <= 1e-12 * scale;
        if exhausted || step == limit || (step >= count + 4 && step % 3 == 0) {
            let (converged, enough) = ritz(&alpha, &beta, norm, count);
            if enough || exhausted || (step == limit && !converged.is_empty()) {
                return Ok(converged.into_iter().map(|(theta, s)| (1.0 / theta, combine(&q, &s))).collect());
            }
        }
        if step == limit {
            return lower_bound(&alpha, &beta, norm, &q);
        }
        beta.push(norm);
    }
    Err(Error::NotConverged)
}

/// Bei fast reinem Zug liegen die Beulwerte sehr hoch und dicht beieinander, dann ist nach allen Schritten noch keiner
/// genau. Ein Eigenwert 1/lambda liegt höchstens um das Residuum neben dem Näherungswert: Der größere Wert gibt einen
/// Beulwert auf der sicheren Seite. Ohne ihn gingen auch alle anderen Nachweise verloren.
fn lower_bound(alpha: &[f64], beta: &[f64], next: f64, q: &[Vec<f64>]) -> Result<Vec<(f64, Vec<f64>)>, Error> {
    let n = alpha.len();
    let Ok(eigen) = tridiagonal(alpha, beta).self_adjoint_eigen(Side::Lower) else { return Err(Error::NotConverged) };
    let theta = eigen.S()[n - 1] + next * eigen.U()[(n - 1, n - 1)].abs();
    if theta <= 0.0 {
        return Ok(Vec::new());
    }
    let s: Vec<f64> = (0..n).map(|j| eigen.U()[(j, n - 1)]).collect();
    Ok(vec![(1.0 / theta, combine(q, &s))])
}

fn tridiagonal(alpha: &[f64], beta: &[f64]) -> Mat<f64> {
    let n = alpha.len();
    Mat::from_fn(n, n, |i, j| if i == j { alpha[i] } else if i.abs_diff(j) == 1 { beta[i.min(j)] } else { 0.0 })
}

/// Auskonvergierte größte Eigenwerte der Tridiagonalmatrix mit Vektoren; dazu, ob keine weiteren zu erwarten sind
fn ritz(alpha: &[f64], beta: &[f64], next: f64, count: usize) -> (Vec<(f64, Vec<f64>)>, bool) {
    let n = alpha.len();
    let Ok(eigen) = tridiagonal(alpha, beta).self_adjoint_eigen(Side::Lower) else { return (Vec::new(), false) };
    let largest = (0..n).fold(0f64, |m, i| m.max(eigen.S()[i].abs()));
    let mut found = Vec::new();
    for i in (0..n).rev().take(count) {
        let theta = eigen.S()[i];
        if theta <= 1e-9 * largest {
            // Nur noch Lasten, die nicht zum Beulen führen
            return (found, next * eigen.U()[(n - 1, i)].abs() <= TOLERANCE * largest);
        }
        if next * eigen.U()[(n - 1, i)].abs() > TOLERANCE * theta {
            return (found, false);
        }
        found.push((theta, (0..n).map(|j| eigen.U()[(j, i)]).collect()));
    }
    (found, true)
}

fn combine(q: &[Vec<f64>], s: &[f64]) -> Vec<f64> {
    let mut x = vec![0.0; q[0].len()];
    for (qk, sk) in q.iter().zip(s) {
        x.iter_mut().zip(qk).for_each(|(x, q)| *x += sk * q);
    }
    x
}

#[cfg(test)]
mod tests {
    use super::*;

    /// Diagonalmatrizen: Beulwerte sind -k/g für g < 0; Einträge mit g > 0 beulen nicht.
    #[test]
    fn eigenvalues_of_diagonal_matrices() {
        let n = 60;
        let a = Matrix {
            n,
            start: (0..=n as u32).collect(),
            column: (0..n as u32).collect(),
            k: (0..n).map(|i| 1.0 + i as f64).collect(),
            g: (0..n).map(|i| if i % 2 == 0 { -1.0 } else { 1.0 }).collect(),
        };
        let f = Factor::new(&a, true).unwrap();
        let r = buckling(&a, &f, 3, &|| false).unwrap();
        for (value, expected) in r.iter().map(|m| m.0).zip([1.0, 3.0, 5.0]) {
            assert!((value - expected).abs() < 1e-8, "{value}");
        }
        assert!(matches!(buckling(&a, &f, 3, &|| true), Err(Error::Cancelled)));
        let tension = Matrix { g: vec![1.0; n], ..a };
        assert!(buckling(&tension, &f, 3, &|| false).unwrap().is_empty());
    }

    /// Fast nur Zug: Die Beulwerte sind sehr hoch, liegen dicht beieinander und konvergieren langsam.
    #[test]
    fn slow_convergence_ends_on_the_safe_side() {
        let n = 5000;
        let a = Matrix {
            n,
            start: (0..=n as u32).collect(),
            column: (0..n as u32).collect(),
            k: vec![1.0; n],
            g: (0..n).map(|i| if i % 2 == 0 { i as f64 / n as f64 } else { -1e-6 * i as f64 / n as f64 }).collect(),
        };
        let f = Factor::new(&a, true).unwrap();
        let r = buckling(&a, &f, 3, &|| false).unwrap();
        let expected = 1e6 / (1.0 - 1.0 / n as f64);
        assert!(r[0].0 <= expected * (1.0 + 1e-6) && r[0].0 > 0.01 * expected, "{}", r[0].0);
    }

    #[test]
    fn singular_matrix_is_reported() {
        let a = Matrix { n: 2, start: vec![0, 2, 3], column: vec![0, 1, 1], k: vec![1.0, 2.0, 1.0], g: vec![] };
        assert!(matches!(Factor::new(&a, true), Err(Error::Singular)));
    }
}
