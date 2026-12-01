import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

/**
 * Creates a STOMP-over-SockJS client configured with JWT authentication headers
 * for real-time auction bid broadcasting and live match score updates.
 */
export function createStompClient({ onConnect, onDisconnect, onError }) {
  const token = localStorage.getItem('crickee_token');

  const client = new Client({
    webSocketFactory: () => new SockJS('/ws'),
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 2500,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: (frame) => {
      onConnect?.(client, frame);
    },
    onWebSocketClose: () => {
      onDisconnect?.();
    },
    onStompError: (frame) => {
      onError?.(frame.headers['message'] || 'WebSocket STOMP error');
    },
  });

  client.activate();
  return client;
}
