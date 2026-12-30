import { Client, type IFrame } from "@stomp/stompjs";
import { useEffect, useEffectEvent, useState } from "react";
import { getApi } from "@/lib/api";

const RECONNECT_MS = 5_000;
const HEARTBEAT_MS = 10_000;

/** Phần của client STOMP được dùng tới; kiểm thử thay bằng bản giả. */
export interface Connection {
  start(): void;
  stop(): void;
}

export interface TopicEvents {
  onMessage(body: unknown): void;
  onConnected(connected: boolean): void;
}

/**
 * Nghe một kênh, tự nối lại khi đứt. Access token chỉ sống 15 phút: bị từ chối vì hết hạn thì làm mới phiên rồi mới nối
 * lại. Thiếu quyền thì dừng hẳn, nối lại cũng vậy.
 */
export function openTopic(topic: string, events: TopicEvents, webSocketFactory?: () => WebSocket): Connection {
  const { session } = getApi();
  let used = session.credential;
  let expired = false;
  let stopped = false;
  const client = new Client({
    brokerURL: `${location.protocol === "https:" ? "wss" : "ws"}://${location.host}/ws`,
    webSocketFactory,
    reconnectDelay: RECONNECT_MS,
    connectionTimeout: 2 * HEARTBEAT_MS,
    heartbeatIncoming: HEARTBEAT_MS,
    heartbeatOutgoing: HEARTBEAT_MS,
    beforeConnect: async () => {
      if (expired) {
        try {
          await session.renew(used);
        } catch {
          // Mất mạng thì lần nối sau thử lại; hết phiên thì màn này được gỡ khỏi trang.
        }
      }
      expired = false;
      used = session.credential;
      client.connectHeaders = { Authorization: `Bearer ${used.accessToken}` };
    },
    onConnect: () => {
      client.subscribe(topic, ({ body }) => events.onMessage(JSON.parse(body)));
      events.onConnected(true);
    },
    onStompError: ({ headers }: IFrame) => {
      if (headers.message === "UNAUTHENTICATED") {
        expired = true;
      } else if (headers.message === "FORBIDDEN" || headers.message === "PASSWORD_CHANGE_REQUIRED") {
        void client.deactivate();
      }
    },
    onWebSocketClose: () => {
      if (!stopped) {
        events.onConnected(false);
      }
    },
  });
  return {
    start: () => client.activate(),
    stop: () => {
      stopped = true;
      void client.deactivate();
    },
  };
}

/** Nghe `topic` trong lúc thành phần còn trên màn. Trả về `true` khi đang có kết nối trực tiếp. */
export function useTopic(topic: string, onMessage: (body: unknown) => void, onReady: () => void): boolean {
  const [connected, setConnected] = useState(false);
  const receive = useEffectEvent(onMessage);
  const ready = useEffectEvent(onReady);
  useEffect(() => {
    const connection = openTopic(topic, {
      onMessage: (body) => receive(body),
      onConnected: (now) => {
        setConnected(now);
        if (now) {
          ready();
        }
      },
    });
    connection.start();
    return () => connection.stop();
  }, [topic]);
  return connected;
}
