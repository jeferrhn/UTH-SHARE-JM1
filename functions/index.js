const { onRequest } = require("firebase-functions/v2/https");
const { onObjectFinalized } = require("firebase-functions/v2/storage");
const admin = require("firebase-admin");
const { logger } = require("firebase-functions");

admin.initializeApp();

// Enviar notificación manual desde el panel
exports.sendAdminNotification = onRequest({ cors: true }, async (req, res) => {
    if (req.method !== 'POST') {
        return res.status(405).send('Método no permitido');
    }

    const { title, body, topic, image } = req.body;

    if (!title || !body) {
        return res.status(400).send('Faltan campos obligatorios: title y body');
    }

    const message = {
        notification: { title, body },
        topic: topic || 'all_users'
    };

    if (image) {
        message.data = { image: image };
    }

    try {
        const response = await admin.messaging().send(message);
        res.status(200).send({ success: true, messageId: response });
    } catch (error) {
        logger.error("Error enviando notificación:", error);
        res.status(500).send({ success: false, error: error.message });
    }
});

// Notificar automáticamente al cargar un archivo
exports.notifyNewFileUpload = onObjectFinalized(async (event) => {
    const filePath = event.data.name;

    // Ignorar archivos en la carpeta de notificaciones para evitar bucles
    if (filePath.startsWith('notifications/')) return;

    const fileName = filePath.split('/').pop();
    const folder = filePath.split('/')[0] || 'Raíz';

    const message = {
        notification: {
            title: "📂 Nuevo archivo cargado",
            body: `Se ha subido "${fileName}" en la carpeta ${folder}.`
        },
        topic: 'all_users'
    };

    try {
        await admin.messaging().send(message);
        logger.log(`Notificación enviada para: ${filePath}`);
    } catch (error) {
        logger.error("Error en notificación de archivo:", error);
    }
});
