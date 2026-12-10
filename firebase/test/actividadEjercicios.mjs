// Prueba de las reglas de la actividad con los ejercicios (usuarios/{uid}/ejercicioActividad/{clave}: vista, corazón y calificación) y de sus
// contadores públicos (ejercicioStats/{clave}) contra los emuladores de Auth y Firestore (con firebase/firestore.rules cargado):
//   firebase emulators:start --only auth,firestore --project nutrigajo      (en otra terminal)
//   node firebase/test/actividadEjercicios.mjs
// Los puertos son 9099 (Auth) y 8080 (Firestore); no hace falta cuenta de Firebase.
import assert from "node:assert/strict";

const AUTH = "http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=x";
const BASE = "projects/nutrigajo/databases/(default)/documents";
const FS = `http://127.0.0.1:8080/v1/${BASE}`;

const valor = (x) => {
  if (typeof x === "boolean") return { booleanValue: x };
  if (Number.isInteger(x)) return { integerValue: String(x) };
  if (typeof x === "number") return { doubleValue: x };
  return { stringValue: x };
};
const campos = (d) => Object.fromEntries(Object.entries(d).map(([k, x]) => [k, valor(x)]));

async function pedir(url, token, cuerpo, metodo) {
  const r = await fetch(url, {
    method: metodo ?? (cuerpo ? "POST" : "GET"),
    headers: { "Content-Type": "application/json", ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: cuerpo ? JSON.stringify(cuerpo) : undefined,
  });
  return r.status;
}
const commit = (token, ...writes) => pedir(`${FS}:commit`, token, { writes });
const leer = (token, ruta) => pedir(`${FS}/${ruta}`, token);
const borrar = (token, ruta) => commit(token, { delete: `${BASE}/${ruta}` });

async function cuenta(correo) {
  const r = await fetch(AUTH, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ email: correo, password: "prueba-" + Math.random(), returnSecureToken: true }) });
  const d = await r.json();
  return { uid: d.localId, token: d.idToken };
}

// La escritura de la actividad de una persona y la de los contadores, como las hace la app (un lote; los contadores con increment, como
// `set(..., merge)` con FieldValue.increment). `cambio` son los incrementos que se piden.
const actividad = (c, clave, a) => ({ update: { name: `${BASE}/usuarios/${c.uid}/ejercicioActividad/${clave}`, fields: campos(a) } });
const contadores = (clave, cambio, extra = {}) => ({
  update: { name: `${BASE}/ejercicioStats/${clave}`, fields: campos(extra) },
  updateMask: { fieldPaths: Object.keys(extra) },
  updateTransforms: Object.entries(cambio).map(([fieldPath, n]) => ({ fieldPath, increment: { integerValue: String(n) } })),
});
const sinCambio = { vistas: 0, guardados: 0, calificacionSuma: 0, calificaciones: 0 };
const lote = (c, clave, a, cambio) => commit(c.token, actividad(c, clave, a), contadores(clave, { ...sinCambio, ...cambio }));

const sufijo = Math.random().toString(16).slice(2, 8);
const ana = await cuenta(`ana${sufijo}@prueba.test`);
const beto = await cuenta(`beto${sufijo}@prueba.test`);
const clave = `c_${Math.floor(1000 + Math.random() * 8999)}`;

// ---- la primera vista suma una; pedir más, o sumar sin que cambie la actividad, no
assert.equal(await lote(ana, clave, { vista: true, guardado: false, calificacion: 0 }, { vistas: 1 }), 200, "la primera vista suma una");
assert.equal(await lote(ana, clave, { vista: true, guardado: false, calificacion: 0 }, { vistas: 5 }), 403, "no se suman cinco vistas de una");
assert.equal(await commit(ana.token, contadores(clave, { ...sinCambio, vistas: 1 })), 403, "los contadores no suben sin que cambie la actividad");
assert.equal(await lote(ana, clave, { vista: true, guardado: false, calificacion: 0 }, { vistas: 1 }), 403, "una segunda vista de la misma persona no cuenta");
assert.equal(await lote(ana, clave, { vista: false, guardado: false, calificacion: 0 }, { vistas: -1 }), 403, "una vista no se quita");

// ---- el corazón se pone y se quita, y cada cosa mueve el contador una vez
assert.equal(await lote(ana, clave, { vista: true, guardado: true, calificacion: 0 }, { guardados: 1 }), 200, "guardar suma un corazón");
assert.equal(await lote(ana, clave, { vista: true, guardado: true, calificacion: 0 }, { guardados: 1 }), 403, "guardar dos veces no suma dos");
assert.equal(await lote(ana, clave, { vista: true, guardado: false, calificacion: 0 }, { guardados: -1 }), 200, "quitar el corazón lo resta");

// ---- la calificación: de 1 a 5, una por persona y se puede cambiar
assert.equal(await lote(ana, clave, { vista: true, guardado: false, calificacion: 4 }, { calificacionSuma: 4, calificaciones: 1 }), 200, "calificar con 4");
assert.equal(await lote(ana, clave, { vista: true, guardado: false, calificacion: 5 }, { calificacionSuma: 1 }), 200, "cambiar a 5 solo mueve la suma");
assert.equal(await lote(ana, clave, { vista: true, guardado: false, calificacion: 5 }, { calificacionSuma: 5, calificaciones: 1 }), 403, "una persona no cuenta dos calificaciones");
assert.equal(await lote(ana, clave, { vista: true, guardado: false, calificacion: 6 }, { calificacionSuma: 1, calificaciones: 0 }), 403, "no hay un 6");
assert.equal(await lote(ana, clave, { vista: true, guardado: false, calificacion: -1 }, { calificacionSuma: -6 }), 403, "tampoco un número negativo");

// ---- otra persona suma sobre los mismos contadores, pero no toca lo de nadie
assert.equal(await lote(beto, clave, { vista: true, guardado: true, calificacion: 3 }, { vistas: 1, guardados: 1, calificacionSuma: 3, calificaciones: 1 }), 200, "otra persona suma a lo que ya hay");
assert.equal(await commit(beto.token, actividad(ana, clave, { vista: true, guardado: true, calificacion: 5 }), contadores(clave, { ...sinCambio, guardados: 1 })), 403, "no se escribe la actividad de otra persona");
assert.equal(await leer(beto.token, `usuarios/${ana.uid}/ejercicioActividad/${clave}`), 403, "la actividad de otra persona no se lee");
assert.equal(await leer(ana.token, `usuarios/${ana.uid}/ejercicioActividad/${clave}`), 200, "la propia sí");
assert.equal(await leer(beto.token, `ejercicioStats/${clave}`), 200, "los contadores los lee cualquier sesión");
assert.equal(await leer(null, `ejercicioStats/${clave}`), 403, "sin sesión no se leen");

// ---- no se borra la actividad (borrar y volver a ver inflaría la cuenta) ni los contadores
assert.equal(await borrar(ana.token, `usuarios/${ana.uid}/ejercicioActividad/${clave}`), 403, "la actividad no se borra");
assert.equal(await borrar(ana.token, `ejercicioStats/${clave}`), 403, "los contadores no se borran");

// ---- forma de los datos
assert.equal(await commit(ana.token, actividad(ana, `c_${clave.slice(2)}9`, { vista: true, guardado: false, calificacion: 0, extra: "x" }), contadores(`c_${clave.slice(2)}9`, { ...sinCambio, vistas: 1 })), 403, "la actividad no lleva campos de más");
assert.equal(await commit(ana.token, actividad(ana, `c_${clave.slice(2)}8`, { vista: true, guardado: false, calificacion: 0 }), contadores(`c_${clave.slice(2)}8`, { ...sinCambio, vistas: 1 }, { extra: 1 })), 403, "los contadores no llevan campos de más");
assert.equal(await commit(ana.token, actividad(ana, `x_${clave.slice(2)}`, { vista: true, guardado: false, calificacion: 0 }), contadores(`x_${clave.slice(2)}`, { ...sinCambio, vistas: 1 })), 403, "la clave es «b_» o «c_»");
assert.equal(await commit(ana.token, actividad(ana, `b_${"a".repeat(41)}`, { vista: true, guardado: false, calificacion: 0 }), contadores(`b_${"a".repeat(41)}`, { ...sinCambio, vistas: 1 })), 403, "una clave larguísima no");
// un ejercicio del banco de entrenadores (id de Firestore) sí cabe
assert.equal(await lote(ana, "b_Kq3xZpA9mWc2LrT8vYbN", { vista: true, guardado: true, calificacion: 0 }, { vistas: 1, guardados: 1 }), 200, "un ejercicio del banco también");

console.log("actividadEjercicios: todo bien");
