import AsyncStorage from '@react-native-async-storage/async-storage';

import {WS_URL} from '../config/constants';

type MessageHandler = (data: any) => void;

class WebSocketService {
  private ws: WebSocket | null = null;
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
  private handlers: Set<MessageHandler> = new Set();
  private shouldReconnect = true;

  async connect() {
    const token = await AsyncStorage.getItem('token');
    if (!token) {
      return;
    }

    this.shouldReconnect = true;
    this.doConnect(token);
  }

  private doConnect(token: string) {
    if (this.ws?.readyState === WebSocket.OPEN) {
      return;
    }

    this.ws = new WebSocket(`${WS_URL}?token=${token}`);

    this.ws.onopen = () => {
      console.log('[WS] connected');
      if (this.reconnectTimer) {
        clearTimeout(this.reconnectTimer);
        this.reconnectTimer = null;
      }
    };

    this.ws.onmessage = e => {
      try {
        const data = JSON.parse(e.data);
        console.log('[WS] message:', data);
        this.handlers.forEach(fn => fn(data));
      } catch {
        console.log('[WS] raw:', e.data);
      }
    };

    this.ws.onerror = e => {
      console.warn('[WS] error', e);
    };

    this.ws.onclose = () => {
      console.log('[WS] closed');
      if (this.shouldReconnect) {
        this.scheduleReconnect(token);
      }
    };
  }

  private scheduleReconnect(token: string) {
    if (this.reconnectTimer) {
      return;
    }
    console.log('[WS] reconnecting in 5s...');
    this.reconnectTimer = setTimeout(() => {
      this.doConnect(token);
    }, 5000);
  }

  disconnect() {
    this.shouldReconnect = false;
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    this.ws?.close();
    this.ws = null;
  }

  send(data: unknown) {
    if (this.ws?.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(data));
    }
  }

  /** Подписаться на все входящие сообщения */
  onMessage(handler: MessageHandler) {
    this.handlers.add(handler);
    return () => {
      this.handlers.delete(handler);
    };
  }
}

export const wsService = new WebSocketService();
