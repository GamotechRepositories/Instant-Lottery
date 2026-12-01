import { useEffect, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { useGameStore } from '../store/gameStore';
import { useAuthStore } from '../store/authStore';

const WS_URL = import.meta.env.VITE_WS_URL || '/ws';

export function useLotterySocket(onRoundSettled) {
  const selectedMode = useGameStore((s) => s.selectedMode);
  const setCurrentRound = useGameStore((s) => s.setCurrentRound);
  const setBalanceMinor = useGameStore((s) => s.setBalanceMinor);
  const setWsConnected = useGameStore((s) => s.setWsConnected);
  const setLastResultEvent = useGameStore((s) => s.setLastResultEvent);
  const fetchCurrentRound = useGameStore((s) => s.fetchCurrentRound);
  const fetchWalletBalance = useGameStore((s) => s.fetchWalletBalance);
  const user = useAuthStore((s) => s.user);
  const wsConnected = useGameStore((s) => s.wsConnected);

  const clientRef = useRef(null);
  const onSettledRef = useRef(onRoundSettled);
  onSettledRef.current = onRoundSettled;

  useEffect(() => {
    let active = true;
    fetchCurrentRound(selectedMode).catch(() => {});

    const client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),
      reconnectDelay: 3000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        if (!active) return;
        setWsConnected(true);

        client.subscribe(`/topic/game/${selectedMode}`, (frame) => {
          try {
            const event = JSON.parse(frame.body);
            setCurrentRound({
              roundId: event.roundId,
              gameMode: event.gameMode,
              periodNumber: event.periodNumber,
              status: event.status,
              remainingSeconds: event.remainingSeconds,
              bettingRemainingSeconds: event.bettingRemainingSeconds,
              resultNumber: event.resultNumber,
              resultColors: event.resultColors || [],
              bigSmall: event.bigSmall,
              serverSeedHash: event.serverSeedHash,
              revealedServerSeed: event.revealedServerSeed,
              serverTime: event.serverTime,
            });

            if (event.eventType === 'ROUND_RESULT' || event.eventType === 'ROUND_SETTLED') {
              onSettledRef.current?.(event);
            }
          } catch {
            // ignore malformed frame
          }
        });

        if (user?.id) {
          client.subscribe(`/topic/user/${user.id}`, (frame) => {
            try {
              const event = JSON.parse(frame.body);
              if (typeof event.availableBalanceMinor === 'number') {
                setBalanceMinor(event.availableBalanceMinor);
              }
              if (event.eventType === 'BET_RESULT') {
                setLastResultEvent(event.payload);
                fetchWalletBalance().catch(() => {});
              }
            } catch {
              // ignore malformed frame
            }
          });
        }
      },
      onDisconnect: () => {
        if (active) setWsConnected(false);
      },
      onWebSocketClose: () => {
        if (active) setWsConnected(false);
      },
      onStompError: () => {
        if (active) setWsConnected(false);
      },
    });

    client.activate();
    clientRef.current = client;

    return () => {
      active = false;
      setWsConnected(false);
      client.deactivate();
    };
  }, [selectedMode, user?.id]);

  // REST polling fallback whenever WebSocket is disconnected
  useEffect(() => {
    if (wsConnected) return;
    const interval = setInterval(() => {
      fetchCurrentRound(selectedMode).catch(() => {});
      if (user?.id) {
        fetchWalletBalance().catch(() => {});
      }
    }, 2000);
    return () => clearInterval(interval);
  }, [wsConnected, selectedMode, user?.id]);
}
