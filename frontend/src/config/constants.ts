import {
  API_BASE_URL as ENV_API_URL,
  SUPPORT_PHONE as ENV_SUPPORT_PHONE,
  WS_URL as ENV_WS_URL,
} from '@env';

export const API_BASE_URL = ENV_API_URL || 'http://localhost:8080/api/v1';
export const WS_URL = ENV_WS_URL || 'ws://localhost:8080/ws';
export const SUPPORT_PHONE = ENV_SUPPORT_PHONE || '+7 (900) 000-00-00';
