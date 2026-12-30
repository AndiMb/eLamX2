"""Second way to the buckling loads of composite tubes, independent of TubeBuckling.java.

Semi-analytical ring elements: Fourier term exp(i*n*theta) around the tube, Lagrange polynomials of order P along it.
Differences to the Java calculation, which is a Ritz series with the shell theory of Sanders and the ABD matrix:
- displacements u + z*bx, v + z*bt, w; strains of the cylinder in 3D coordinates, integrated over each ply (no ABD matrix,
  no shell theory). The transverse shear stiffness is so large that the wall behaves like a Kirchhoff shell, as in Java.
- the initial stresses act on all displacement gradients, external pressure is a follower load from the enclosed volume.
- local functions, so buckles at the ends are resolved.
Ends: v = w = bt = 0, u and the slope are free (simply supported). Prebuckling state: membrane forces only, as in Java.

Usage: python ring_elements.py > tubes.csv   (needs numpy and scipy, takes a few minutes)
"""
import multiprocessing
import numpy as np
import scipy.sparse as sp
import scipy.sparse.linalg as sla

P = 4
MATERIALS = [(181000., 10300., .28, 7170.), (141000., 9340., .35, 4500.), (54000., 18000., .25, 9000.),
             (70000., 70000., .3, 35000. / 1.3)]
LOADS = ["AXIAL", "LATERAL", "HYDROSTATIC", "TORSION_POSITIVE", "TORSION_NEGATIVE"]


def q_bar(mat, deg):
    e1, e2, nu, g = mat
    d = 1 - nu * nu * e2 / e1
    q = np.array([[e1 / d, nu * e2 / d, 0], [nu * e2 / d, e2 / d, 0], [0, 0, g]])
    c, s = np.cos(np.radians(deg)), np.sin(np.radians(deg))
    t = np.array([[c * c, s * s, c * s], [s * s, c * c, -c * s], [-2 * c * s, 2 * c * s, c * c - s * s]])
    return t.T @ q @ t


def basis(p):
    """Lagrange polynomials at Gauss-Lobatto nodes with their derivatives at p + 1 Gauss points on [-1, 1]"""
    nodes = np.concatenate([[-1.], np.polynomial.legendre.Legendre.basis(p).deriv().roots().real, [1.]])
    x, w = np.polynomial.legendre.leggauss(p + 1)
    n = np.empty((p + 1, p + 1))
    d = np.empty((p + 1, p + 1))
    for j in range(p + 1):
        poly = np.polynomial.Polynomial.fromroots(np.delete(nodes, j))
        poly = poly / poly(nodes[j])
        n[:, j] = poly(x)
        d[:, j] = poly.deriv()(x)
    return nodes, x, w, n, d


NODES, XG, WG, N, DN = basis(P)


class Tube:
    """plies from the outside to the inside as (angle, thickness), r at the middle of the wall"""

    def __init__(self, mat, plies, r, length, elements=None):
        self.mat, self.plies, self.r, self.length = mat, plies, r, length
        self.t = sum(t for _, t in plies)
        wave = np.sqrt(r * self.t)
        if elements is None:
            elements = int(max(16, min(160, np.ceil(length / wave))))
        # finer towards the ends, where couplings let short buckles arise
        s = np.linspace(0, 1, elements + 1)
        self.x = length * (s - .4 * np.sin(2 * np.pi * s) / (2 * np.pi))

    def matrices(self, n, load):
        """K and G with K x = load * G x"""
        r, t = self.r, self.t
        zg, zw = np.polynomial.legendre.leggauss(3)
        points = []
        z = t / 2
        for deg, h in self.plies:
            q = q_bar(self.mat, deg)
            for a, b in zip(zg, zw):
                points.append((z - h / 2 + a * h / 2, b * h / 2, q))
            z -= h
        shear = 2e3 * max(p[2][0, 0] + p[2][1, 1] for p in points) * t
        size = 5 * (P * (len(self.x) - 1) + 1)
        rows, cols, kv, gv = [], [], [], []
        i_n = 1j * n
        for e in range(len(self.x) - 1):
            half = (self.x[e + 1] - self.x[e]) / 2
            m = 5 * (P + 1)
            ke = np.zeros((m, m), complex)
            ge = np.zeros((m, m), complex)
            for k in range(P + 1):
                f, d = N[k], DN[k] / half
                w = WG[k] * half

                def row(**terms):
                    b = np.zeros(m, complex)
                    for name, value in terms.items():
                        b["u v w bx bt".split().index(name)::5] = value
                    return b
                for zz, wz, q in points:
                    rz = r + zz
                    b = np.array([row(u=d, bx=zz * d),
                                  row(v=i_n * f / rz, bt=i_n * zz * f / rz, w=f / rz),
                                  row(v=d, bt=zz * d, u=i_n * f / rz, bx=i_n * zz * f / rz)])
                    ke += w * wz * rz / r * (b.conj().T @ q @ b)
                b = np.array([row(bx=f, w=d), row(bt=f, v=-f / r, w=i_n * f / r)])
                ke += w * shear * (b.conj().T @ b)
                gx = [row(u=d), row(v=d), row(w=d)]
                gt = [row(u=i_n * f / r), row(v=i_n * f / r, w=f / r), row(w=i_n * f / r, v=-f / r)]
                outer = lambda a, b: np.outer(a.conj(), b)
                # -(work of the membrane forces of a unit load) = x^H G x
                if load == "AXIAL":
                    g = sum(outer(a, a) for a in gx)
                elif load.startswith("TORSION"):
                    sign = 1. if load == "TORSION_POSITIVE" else -1.
                    g = -sign * sum(outer(a, b) + outer(b, a) for a, b in zip(gx, gt))
                else:
                    g = r * sum(outer(a, a) for a in gt)
                    if load == "HYDROSTATIC":
                        g = g + r / 2 * sum(outer(a, a) for a in gx)
                    # second-order change of the enclosed volume per area
                    u, v, wr = row(u=f), row(v=f), row(w=f)
                    ut, vt, wt = i_n * u, i_n * v, i_n * wr
                    ux, vx = gx[0], gx[1]
                    sym = lambda a, b: outer(a, b) + outer(b, a)
                    g = g - .5 / r * (sym(wr, wr) + sym(wr, vt) - sym(v, wt) + sym(v, v)
                                      + r * (2 * sym(wr, ux) + sym(vt, ux) - sym(ut, vx)))
                ge += w * g
            index = 5 * P * e + np.arange(m)
            rows.append(np.repeat(index, m))
            cols.append(np.tile(index, m))
            kv.append(ke.ravel())
            gv.append(ge.ravel())
        fixed = [1, 2, 4, size - 4, size - 3, size - 1]
        if n == 0:
            fixed += [0]
        free = np.setdiff1d(np.arange(size), fixed)
        build = lambda v: sp.csc_matrix((np.concatenate(v), (np.concatenate(rows), np.concatenate(cols))), (size, size))[free][:, free]
        return build(kv), build(gv)

    def load_for(self, n, load):
        k, g = self.matrices(n, load)
        lu = sla.splu(k, permc_spec="MMD_AT_PLUS_A")
        inverse = sla.LinearOperator(k.shape, lu.solve, dtype=complex)
        mu = sla.eigsh(g, k=1, M=k, Minv=inverse, which="LA", return_eigenvectors=False, tol=1e-9)[0]
        return 1 / mu if mu > 0 else np.inf

    def critical(self, load):
        """smallest load over all n; n goes beyond the wave number of the local buckles"""
        best = (np.inf, -1)
        last = int(2.2 * np.sqrt(self.r / self.t)) + 8
        n = 2 if load in ("LATERAL", "HYDROSTATIC") else 0
        while n <= max(last, best[1] + 6):
            best = min(best, (self.load_for(n, load), n))
            n += 1
        return best


def cases():
    rng = np.random.default_rng(20261230)
    for i in range(20):
        mat = int(rng.integers(3))
        count = int(rng.integers(2, 9))
        kind = ["any", "symmetric", "antisymmetric", "unbalanced"][i % 4]
        angles = [int(a) for a in rng.choice(np.arange(-85, 95, 5), count)]
        if kind == "symmetric":
            angles = angles + angles[::-1]
        elif kind == "antisymmetric":
            angles = angles + [-a if abs(a) != 90 else a for a in angles[::-1]]
        elif kind == "unbalanced":
            angles = [abs(a) if a else 30 for a in angles]
        ply = float(rng.choice([.125, .2, .25]))
        t = ply * len(angles)
        r = float(np.round(t * np.exp(rng.uniform(np.log(20), np.log(200))), 1))
        length = float(np.round(r * np.exp(rng.uniform(np.log(.7), np.log(12))), 0))
        yield kind, LOADS[int(i * 7 % 5)], mat, ply, angles, r, length


def long_cases():
    """Tubes long enough for the Java calculation to look for short buckles on a part of the length"""
    yield "antisymmetric", "AXIAL", 0, .125, [45] * 4 + [-45] * 4, 50., 300.
    yield "antisymmetric", "AXIAL", 0, .125, [45] * 4 + [-45] * 4, 50., 320.
    rng = np.random.default_rng(20261231)
    for i in range(6):
        count = int(rng.integers(2, 6))
        angles = [int(a) for a in rng.choice(np.arange(-85, 95, 5), count)]
        if i % 3 == 1:
            angles = angles + [-a if abs(a) != 90 else a for a in angles[::-1]]
        elif i % 3 == 2:
            angles = [abs(a) if a else 30 for a in angles]
        t = .125 * len(angles)
        r = float(np.round(t * np.exp(rng.uniform(np.log(40), np.log(250))), 1))
        yield ["any", "antisymmetric", "unbalanced"][i % 3], "AXIAL", int(rng.integers(3)), .125, angles, r, float(np.round(r * rng.uniform(5, 12), 0))


# two limits for which TubeTest also has formulas; n above 12 is left out here, there the loads rise or lie very close together
ISOTROPIC = [("AXIAL", 1000., 5000.), ("TORSION_POSITIVE", 100., 20000.)]


def line(case):
    kind, load, mat, ply, angles, r, length = case
    m = MATERIALS[mat]
    plies = [(a, ply) for a in angles]
    tube = Tube(m, plies, r, length)
    if kind == "isotropic":
        value, n = min((tube.load_for(n, load), n) for n in range(1, 13))
    else:
        value, n = tube.critical(load)
    fine = Tube(m, plies, r, length, int(1.5 * (len(tube.x) - 1))).load_for(n, load)
    return ";".join(map(str, [kind, load, *m, ply, " ".join(map(str, angles)), r, length, f"{value:.7g}", n, f"{fine:.7g}"]))


if __name__ == "__main__":
    print("# Buckling loads of tubes from ring_elements.py (Fourier ring elements, seeds 20261230 and 20261231), axial and torsion in N/mm, pressure in MPa")
    print("# kind;load;E1;E2;nu12;G12;ply thickness;angles from the outside;mean radius;length;buckling load;n;buckling load with 1.5 times the elements")
    isotropic = [("isotropic", load, 3, 1., [0], r, length) for load, r, length in ISOTROPIC]
    with multiprocessing.Pool(4) as pool:
        for text in pool.imap(line, [*cases(), *long_cases(), *isotropic]):
            print(text, flush=True)
