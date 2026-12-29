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
//! C-Schnittstelle des FE-Kerns, aufgerufen aus `de.elamx.sandwich.kernel.NativeKernel`.
//!
//! Eine Rechnung liefert ein Ergebnisobjekt, aus dem der Aufrufer Felder kopiert und das er wieder freigibt.
//! Fehler kommen als Nummer zurück; auch ein Programmfehler im Kern beendet eLamX² nicht.

pub mod element;
pub mod model;
pub mod solver;

use element::{rotate, Material, Ply};
use model::{Edge, Input, Output, Pressure};
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::sync::atomic::{AtomicI32, Ordering};

/// Bei jeder Änderung der Schnittstelle erhöhen, auch in `NativeKernel.java`
const INTERFACE_VERSION: i32 = 1;

/// Nummern wie in `KernelException.java`
#[derive(Clone, Copy, Debug, PartialEq)]
pub enum Error {
    Input = 1,
    /// Lagerung reicht nicht oder Zahlenwerte liegen zu weit auseinander
    Singular = 2,
    Cancelled = 3,
    NotConverged = 4,
    Memory = 5,
    Internal = 6,
}

/// Liest die Eingabe aus zwei Zahlenlisten. Aufbau siehe `KernelInput.java`.
fn read(ints: &[i32], values: &[f64]) -> Result<Input, Error> {
    let mut i = ints.iter().copied();
    let mut v = values.iter().copied();
    let mut int = || i.next().ok_or(Error::Input);
    let mut value = || v.next().ok_or(Error::Input);
    let mut count = |max: i32| int().and_then(|n| if (0..=max).contains(&n) { Ok(n as usize) } else { Err(Error::Input) });

    let strip = count(1)? == 1;
    let modes = count(50)?;
    let mut edges = [Edge::Free; 4];
    for e in &mut edges {
        *e = [Edge::Free, Edge::Simple, Edge::Clamped][count(2)?];
    }
    let (nx, ny) = (count(100_000)?, count(100_000)?);
    let x = (0..nx).map(|_| value()).collect::<Result<_, _>>()?;
    let y = (0..ny).map(|_| value()).collect::<Result<_, _>>()?;
    let membrane = [value()?, value()?, value()?];
    let mut pressures = Vec::new();
    for _ in 0..count(1000)? {
        pressures.push(Pressure { top: count(1)? == 1, x: [value()?, value()?], y: [value()?, value()?], value: value()? });
    }
    let mut layers = Vec::new();
    for _ in 0..count(1000)? {
        let mut plies = Vec::new();
        for _ in 0..count(100_000)? {
            let (t, angle) = (value()?, value()?);
            let mut m = [0.0; 9];
            for c in &mut m {
                *c = value()?;
            }
            let c = Material { e: [m[0], m[1], m[2]], nu: [m[3], m[4], m[5]], g: [m[6], m[7], m[8]] }.stiffness().ok_or(Error::Input)?;
            plies.push(Ply { t, c: rotate(&c, angle), prestress: [0.0; 3] });
        }
        layers.push(plies);
    }
    if i.next().is_some() || v.next().is_some() {
        return Err(Error::Input);
    }
    Ok(Input { x, y, layers, edges, pressures, membrane, modes, strip })
}

/// Rechnet mit den echten Prozessorkernen; doppelt belegte Kerne bremsen die Zerlegung.
fn run(ints: &[i32], values: &[f64], cancelled: &(dyn Fn() -> bool + Sync)) -> Result<Output, Error> {
    let input = read(ints, values)?;
    let pool = rayon::ThreadPoolBuilder::new().num_threads(num_cpus::get_physical().max(1)).build().map_err(|_| Error::Internal)?;
    pool.install(|| model::solve(input, cancelled))
}

/// Felder des Ergebnisses für die Übergabe
pub struct Solution {
    fields: Vec<Vec<f64>>,
}

impl From<Output> for Solution {
    fn from(o: Output) -> Solution {
        let info = vec![o.unknowns as f64, o.residual, o.times[0], o.times[1], o.times[2], o.strain[0], o.strain[1], o.strain[2]];
        Solution { fields: vec![info, o.displacement, o.face_strain, o.core_stress, o.eigenvalues, o.modes.concat()] }
    }
}

#[no_mangle]
pub extern "C" fn sandwich_interface_version() -> i32 {
    INTERFACE_VERSION
}

/// Rechnet und legt bei Erfolg (Rückgabe 0) das Ergebnis in `solution` ab.
///
/// # Safety
/// `ints` und `values` zeigen auf die angegebene Zahl von Werten, `cancel` auf eine Zahl, die während der
/// Rechnung gültig bleibt und zum Abbrechen auf einen Wert ungleich 0 gesetzt wird.
#[no_mangle]
pub unsafe extern "C" fn sandwich_solve(ints: *const i32, int_count: usize, values: *const f64, value_count: usize, cancel: *const i32, solution: *mut *mut Solution) -> i32 {
    if ints.is_null() || values.is_null() || cancel.is_null() || solution.is_null() {
        return Error::Input as i32;
    }
    *solution = std::ptr::null_mut();
    let (ints, values) = (std::slice::from_raw_parts(ints, int_count), std::slice::from_raw_parts(values, value_count));
    let flag = &*cancel.cast::<AtomicI32>();
    match catch_unwind(AssertUnwindSafe(|| run(ints, values, &|| flag.load(Ordering::Relaxed) != 0))) {
        Ok(Ok(output)) => {
            *solution = Box::into_raw(Box::new(output.into()));
            0
        }
        Ok(Err(error)) => error as i32,
        Err(_) => Error::Internal as i32,
    }
}

/// Zahl der Werte in einem Feld, -1 für ein unbekanntes
///
/// # Safety
/// `solution` stammt aus `sandwich_solve` und ist noch nicht freigegeben.
#[no_mangle]
pub unsafe extern "C" fn sandwich_length(solution: *const Solution, field: i32) -> i64 {
    usize::try_from(field).ok().and_then(|f| (&*solution).fields.get(f)).map_or(-1, |f| f.len() as i64)
}

/// Kopiert ein Feld nach `target`
///
/// # Safety
/// Wie `sandwich_length`; `target` hat Platz für alle Werte des Feldes.
#[no_mangle]
pub unsafe extern "C" fn sandwich_copy(solution: *const Solution, field: i32, target: *mut f64) {
    if let Some(f) = usize::try_from(field).ok().and_then(|f| (&*solution).fields.get(f)) {
        std::ptr::copy_nonoverlapping(f.as_ptr(), target, f.len());
    }
}

/// # Safety
/// `solution` stammt aus `sandwich_solve` und wird danach nicht mehr verwendet.
#[no_mangle]
pub unsafe extern "C" fn sandwich_free(solution: *mut Solution) {
    if !solution.is_null() {
        drop(Box::from_raw(solution));
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn unreadable_input_is_refused() {
        assert!(matches!(read(&[], &[]), Err(Error::Input)));
        assert!(matches!(read(&[0, 0, 3, 0, 0, 0], &[]), Err(Error::Input)));
        let mut solution = std::ptr::null_mut();
        let code = unsafe { sandwich_solve([0, 1].as_ptr(), 2, [0.0].as_ptr(), 1, &0, &mut solution) };
        assert_eq!(code, Error::Input as i32);
        assert!(solution.is_null());
    }
}
