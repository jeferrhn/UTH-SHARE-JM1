const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");

admin.initializeApp();

exports.sendAdminNotification = onRequest({ cors: true }, async (req, res) => {
    // Solo permitir POST
    if (req.method !== 'POST') {
        return res.status(405).send('Método no permitido');
    }

    const { title, body, topic } = req.body;

    if (!title || !body) {
        return res.status(400).send('Faltan campos obligatorios: title y body');
    }

    const targetTopic = topic || 'all_users';

    const message = {
        notification: {
            title: title,
            body: body
        },
        topic: targetTopic
    };

    try {
        const response = await admin.messaging().send(message);
        res.status(200).send({ success: true, messageId: response });
    } catch (error) {
        console.error("Error enviando notificación:", error);
        res.status(500).send({ success: false, error: error.message });
    }
});
