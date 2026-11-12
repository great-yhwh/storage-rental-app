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

export interface LoginResponse {
  token: string;
  id: number;
  firstName: string;
  email: string;
}

export interface RegisterResponse {
  token: string;
  id: number;
  firstName: string;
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

export function login(email: string, password: string) {
  return request<LoginResponse>('/clients/login', {
    method: 'POST',
    body: JSON.stringify({email, password}),
  });
}

export function register(data: {
  firstName: string;
  lastName: string;
  phone: string;
  email: string;
  password: string;
}) {
  return request<RegisterResponse>('/clients', {
    method: 'POST',
    body: JSON.stringify(data),
  });
}

export function getAvailableUnits() {
  return request<StorageUnit[]>('/storage/available');
}
