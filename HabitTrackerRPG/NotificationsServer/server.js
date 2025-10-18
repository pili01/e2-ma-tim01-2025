const express = require('express');
const cors = require('cors');
const admin = require('firebase-admin');
require('dotenv').config();

const app = express();
const PORT = process.env.PORT || 3000;

// Middleware
app.use(cors());
app.use(express.json());

// Initialize Firebase Admin SDK
// You need to set FIREBASE_SERVICE_ACCOUNT environment variable
// or replace with direct path to service account key
let serviceAccount;
try {
    if (process.env.FIREBASE_SERVICE_ACCOUNT) {
        serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT);
    } else {
        // For local development, you can use a file path
        serviceAccount = require('./serviceAccountKey.json');
    }
} catch (error) {
    console.error('Error loading Firebase service account:', error);
    console.log('Please set FIREBASE_SERVICE_ACCOUNT environment variable or add serviceAccountKey.json file');
    process.exit(1);
}

admin.initializeApp({
    credential: admin.credential.cert(serviceAccount),
    projectId: process.env.FIREBASE_PROJECT_ID || 'mobilne2025' // Replace with your project ID
});

const db = admin.firestore();

// Ensure APNs headers contain only string values (APNs requires header values to be strings)
function stringifyHeaders(headers) {
    const out = {};
    if (!headers || typeof headers !== 'object') return out;
    for (const key of Object.keys(headers)) {
        const val = headers[key];
        // Convert null/undefined to empty string, otherwise toString
        out[key] = val === undefined || val === null ? '' : String(val);
    }
    return out;
}

// Routes

// Health check endpoint
app.get('/health', (req, res) => {
    res.json({ status: 'OK', message: 'Habit Tracker Backend is running' });
});

// Send notification endpoint
app.post('/send-notification', async (req, res) => {
    try {
        const { fcmToken, title, body, type, data } = req.body;

        // Validate required fields
        if (!fcmToken || !title || !body) {
            return res.status(400).json({
                error: 'Missing required fields: fcmToken, title, body'
            });
        }

        // Create notification message with offline support
        const message = {
            token: fcmToken,
            notification: {
                title: title,
                body: body
            },
            data: {
                timestamp: new Date().toISOString(),
                type: type || 'general',
                ...data // Include any additional data
            },
            // Android specific settings
            android: {
                // This ensures notification stays in system tray until user opens it
                notification: {
                    icon: 'ic_notification',
                    color: '#FF5722',
                    sound: 'default',
                    // Important for offline: shows notification even when app is closed
                    visibility: 'public',
                    // Makes notification persistent
                    sticky: true,
                    // Shows notification in lock screen
                    visibility: 'public'
                },
                // Time to Live (TTL) - how long FCM will keep the message
                // 4 weeks = 2,419,200 seconds
                ttl: 60 * 60 * 24 * 28, // 28 days
                // Priority for Android - HIGH ensures immediate delivery
                priority: 'high'
            },
            // iOS specific settings  
            apns: {
                payload: {
                    aps: {
                        sound: 'default',
                        // iOS badge count
                        badge: 1,
                        // Content available for background processing
                        'content-available': 1,
                        // Alert delivery ensures it shows even if app is closed
                        alert: {
                            title: title,
                            body: body
                        }
                    }
                },
                headers: stringifyHeaders({
                    // APNs priority 10 = immediate delivery
                    'apns-priority': '10',
                    // APNs expiration - 28 days from now
                    'apns-expiration': Math.floor(Date.now() / 1000) + (60 * 60 * 24 * 28)
                })
            }
        };

        // Send the message
        const response = await admin.messaging().send(message);

        console.log('Successfully sent message:', response);
        res.json({
            success: true,
            messageId: response,
            timestamp: new Date().toISOString()
        });

    } catch (error) {
        console.error('Error sending notification:', error);
        res.status(500).json({
            error: 'Failed to send notification',
            details: error.message
        });
    }
});

// Send notification to user by userId
app.post('/send-notification-to-user', async (req, res) => {
    try {
        const { userId, title, body, type, allianceId, allianceName, inviteId, fromUsername, persistent, showActions, data } = req.body;
        console.log('Request to send notification to user:', req.body);

        // Validate required fields
        if (!userId || !title || !body) {
            return res.status(400).json({
                error: 'Missing required fields: userId, title, body'
            });
        }

        // Get user's FCM tokens from Firestore
        const userDoc = await db.collection('users').doc(userId).get();

        if (!userDoc.exists) {
            return res.status(404).json({
                error: 'User not found'
            });
        }

        const userData = userDoc.data();

        // Get FCM tokens - support both old single token and new multiple tokens format
        let fcmTokens = [];

        if (userData.fcmTokens && Array.isArray(userData.fcmTokens)) {
            // New format: array of tokens
            fcmTokens = userData.fcmTokens.filter(token => token && token.trim() !== '');
        }

        if (fcmTokens.length === 0) {
            return res.status(404).json({
                error: 'User has no FCM tokens'
            });
        }

        // Create base notification message template
        const baseMessage = {
            notification: {
                title: title,
                body: body
            },
            data: {
                timestamp: new Date().toISOString(),
                type: type || 'general',
                userId: userId,
                allianceId: allianceId || '',
                allianceName: allianceName || '',
                inviteId: inviteId || '',
                fromUsername: fromUsername || '',
                persistent: persistent ? 'true' : 'false',
                showActions: showActions ? 'true' : 'false',
                ...data
            },
            // Android specific settings for offline delivery
            android: {
                notification: {
                    icon: 'ic_notification',
                    color: '#FF5722',
                    sound: 'default',
                    visibility: 'public',
                    sticky: true
                },
                // TTL: 28 days for offline storage
                ttl: 60 * 60 * 24 * 28,
                priority: 'high'
            },
            // iOS specific settings
            apns: {
                payload: {
                    aps: {
                        sound: 'default',
                        badge: 1,
                        'content-available': 1,
                        alert: {
                            title: title,
                            body: body
                        }
                    }
                },
                headers: stringifyHeaders({
                    'apns-priority': '10',
                    'apns-expiration': Math.floor(Date.now() / 1000) + (60 * 60 * 24 * 28)
                })
            }
        };

        // Send messages to all user's devices
        const sendPromises = fcmTokens.map(token => {
            const message = {
                ...baseMessage,
                token: token
            };

            return admin.messaging().send(message)
                .then(response => {
                    console.log(`Successfully sent message to user: ${userId}, device token: ${token.substring(0, 20)}...`);
                    return { token: token.substring(0, 20), messageId: response, success: true };
                })
                .catch(error => {
                    console.error(`Failed to send message to user: ${userId}, device token: ${token.substring(0, 20)}...`, error);
                    return { token: token.substring(0, 20), error: error.message, success: false };
                });
        });

        // Wait for all messages to be sent (or fail)
        const results = await Promise.allSettled(sendPromises);
        const successfulSends = results.filter(result =>
            result.status === 'fulfilled' && result.value.success
        );
        const failedSends = results.filter(result =>
            result.status === 'rejected' || (result.status === 'fulfilled' && !result.value.success)
        );

        console.log(`Successfully sent ${successfulSends.length}/${fcmTokens.length} messages to user: ${userId}`);

        res.json({
            success: true,
            totalTokens: fcmTokens.length,
            successfulSends: successfulSends.length,
            failedSends: failedSends.length,
            results: results.map(r => r.status === 'fulfilled' ? r.value : { error: r.reason }),
            userId: userId,
            timestamp: new Date().toISOString()
        });

    } catch (error) {
        console.error('Error sending notification to user:', error);
        res.status(500).json({
            error: 'Failed to send notification to user',
            details: error.message
        });
    }
});

// Get user's FCM token
app.get('/user/:userId/fcm-token', async (req, res) => {
    try {
        const { userId } = req.params;

        const userDoc = await db.collection('users').doc(userId).get();

        if (!userDoc.exists) {
            return res.status(404).json({
                error: 'User not found'
            });
        }

        const userData = userDoc.data();

        // Support both old single token and new multiple tokens format
        let fcmTokens = [];

        if (userData.fcmTokens && Array.isArray(userData.fcmTokens)) {
            // New format: array of tokens
            fcmTokens = userData.fcmTokens.filter(token => token && token.trim() !== '');
        }

        res.json({
            userId: userId,
            hasToken: fcmTokens.length > 0,
            totalTokens: fcmTokens.length,
            fcmToken: (fcmTokens.length > 0 ? fcmTokens[0] : null), // Backward compatibility
            fcmTokens: fcmTokens
        });

    } catch (error) {
        console.error('Error getting user FCM token:', error);
        res.status(500).json({
            error: 'Failed to get user FCM token',
            details: error.message
        });
    }
});

// Send notification to all users in an alliance
app.post('/send-notification-to-alliance', async (req, res) => {
    try {
        const { allianceId, title, body, type, senderUsername, data } = req.body;

        if (!allianceId || !title || !body) {
            return res.status(400).json({ error: 'Missing required fields: allianceId, title, body' });
        }

        // Find all users with this allianceId
        const usersSnapshot = await db.collection('users').where('allianceId', '==', allianceId).get();
        if (usersSnapshot.empty) {
            return res.status(404).json({ error: 'No users found for alliance' });
        }

        const tokens = [];
        usersSnapshot.forEach(doc => {
            const u = doc.data();
            if (u.username !== senderUsername && u.fcmTokens && Array.isArray(u.fcmTokens)) {
                for (const t of u.fcmTokens) {
                    if (t && t.trim() !== '') tokens.push(t);
                }
            }
        });

        if (tokens.length === 0) {
            return res.status(404).json({ error: 'No FCM tokens for alliance members' });
        }

        const baseMessage = {
            notification: { title, body },
            data: {
                timestamp: new Date().toISOString(),
                type: type || 'ALLIANCE_MESSAGE',
                allianceId,
                open_fragment: 'chat',
                ...data
            },
            android: {
                notification: { icon: 'ic_notification', color: '#FF5722', sound: 'default', visibility: 'public', sticky: true },
                ttl: 60 * 60 * 24 * 28,
                priority: 'high'
            },
            apns: {
                payload: { aps: { sound: 'default', badge: 1, 'content-available': 1, alert: { title, body } } },
                headers: stringifyHeaders({ 'apns-priority': '10', 'apns-expiration': Math.floor(Date.now() / 1000) + (60 * 60 * 24 * 28) })
            }
        };

        const sendPromises = tokens.map(token => admin.messaging().send({ ...baseMessage, token }));
        const results = await Promise.allSettled(sendPromises);

        const successCount = results.filter(r => r.status === 'fulfilled').length;
        const failCount = results.length - successCount;

        res.json({ success: true, total: tokens.length, sent: successCount, failed: failCount });
    } catch (error) {
        console.error('Error sending to alliance:', error);
        res.status(500).json({ error: 'Failed to send to alliance', details: error.message });
    }
});

// Update Android app to use HTTP endpoint instead of Firebase Functions
app.listen(PORT, () => {
    console.log(`🚀 Habit Tracker Backend running on port ${PORT}`);
    console.log(`📱 Health check: http://localhost:${PORT}/health`);
    console.log(`📨 Send notification: POST http://localhost:${PORT}/send-notification`);
    console.log(`👤 Send to user: POST http://localhost:${PORT}/send-notification-to-user`);
    console.log(`🛡️  Send to alliance: POST http://localhost:${PORT}/send-notification-to-alliance`);
});
