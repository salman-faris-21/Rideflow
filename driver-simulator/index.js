
const { Client } = require("@stomp/stompjs");
const WebSocket = require("ws");

const driverId = "6285883d-44c9-4082-8ee9-ea69725d611f";

let latitude = 11.055;
let longitude = 75.995;
let intervalId = null;

const client = new Client({
    webSocketFactory: () => new WebSocket("ws://localhost:8082/ws"),

    reconnectDelay: 5000,

    onConnect: () => {
        console.log("Connected to Driver Service WebSocket");

        // Avoid duplicate intervals after reconnection
        if (intervalId) {
            clearInterval(intervalId);
        }

        intervalId = setInterval(() => {
            // Simulate small movement
            latitude += 0.0001;
            longitude += 0.0001;

            const location = {
                latitude,
                longitude
            };

            client.publish({
                destination: `/app/drivers/${driverId}/location`,
                body: JSON.stringify(location)
            });

            console.log("Location sent:", location);
        }, 1000);
    },

    onDisconnect: () => {
        console.log("STOMP disconnected");

        if (intervalId) {
            clearInterval(intervalId);
            intervalId = null;
        }
    },

    onWebSocketClose: () => {
        console.log("WebSocket connection closed");
    },

    onWebSocketError: (error) => {
        console.error("WebSocket error:", error);
    },

    onStompError: (frame) => {
        console.error("STOMP error:", frame.headers.message);
    }
});

client.activate();
