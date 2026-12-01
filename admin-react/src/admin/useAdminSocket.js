import { useEffect, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const WS_URL = import.meta.env.VITE_WS_URL || '/ws';

export function useAdminSocket(onEvent) {
  const handlerRef = useRef(onEvent);
  handlerRef.current = onEvent;

  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),
      reconnectDelay: 4000,
      onConnect: () => {
        client.subscribe('/topic/admin/events', (msg) => {
          try {
            const parsed = JSON.parse(msg.body);
            handlerRef.current?.(parsed);
          } catch {
            // Ignore malformed payload
          }
        });
      },
    });
    client.activate();
    return () => {
      client.deactivate();
    };
  }, []);
}
