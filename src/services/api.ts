import AsyncStorage from '@react-native-async-storage/async-storage';
import {API_BASE_URL} from '../config/constants';

async function getHeaders(): Promise<Record<string, string>> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
  };
  const token = await AsyncStorage.getItem('token');
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  return headers;
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = await getHeaders();
  const res = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers: {...headers, ...(options.headers as Record<string, string>)},
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error ?? `HTTP ${res.status}`);
  }
  return data as T;
}

export interface AuthResponse {
  token: string;
  id: number;
  phone: string;
  firstName?: string;
  lastName?: string;
  email?: string;
}

export interface StorageUnit {
  id: number;
  address: {
    id: number;
    city: string;
    street: string;
    building: string;
    structure: string;
  };
  number: string;
  area: number;
  isPublished: boolean;
}

// Авторизация по телефону и паролю
export function login(phone: string, password: string) {
  return request<AuthResponse>('/clients/login', {
    method: 'POST',
    body: JSON.stringify({phone, password}),
  });
}

// Регистрация по телефону и паролю
export function register(data: {
  phone: string;
  password: string;
  firstName?: string;
  lastName?: string;
  email?: string;
}) {
  return request<AuthResponse>('/clients', {
    method: 'POST',
    body: JSON.stringify(data),
  });
}

// Заполнение профиля
export function updateProfile(data: {
  firstName?: string;
  lastName?: string;
  middleName?: string;
  email?: string;
}) {
  return request<AuthResponse>('/clients/profile', {
    method: 'PUT',
    body: JSON.stringify(data),
  });
}

export function getAvailableUnits() {
  return request<StorageUnit[]>('/storage/available');
}
