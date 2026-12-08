// Asigna el privilegio de administrador a una cuenta de Firebase Auth.
// Ejecutar SOLO en un entorno de confianza (tu equipo). Nunca incluir la
// clave de cuenta de servicio en el APK ni en el repositorio.
//
// Uso:
//   npm install firebase-admin
//   export GOOGLE_APPLICATION_CREDENTIALS=/ruta/privada/serviceAccount.json
//   node set-admin-claim.js <UID_DE_LA_CUENTA_ADMIN>
//
// La cuenta debe ser una cuenta creada para el panel (por ejemplo, correo y
// contrasena), no una cuenta anonima de la app.
const admin = require('firebase-admin');

const uid = process.argv[2];
if (!uid) {
  console.error('Falta el UID. Uso: node set-admin-claim.js <UID>');
  process.exit(1);
}

admin.initializeApp({ credential: admin.credential.applicationDefault() });

admin
  .auth()
  .setCustomUserClaims(uid, { admin: true })
  .then(() => {
    console.log(`Claim admin=true asignado a ${uid}. La cuenta debe volver a iniciar sesion.`);
    process.exit(0);
  })
  .catch((err) => {
    console.error('Error:', err.message);
    process.exit(1);
  });
