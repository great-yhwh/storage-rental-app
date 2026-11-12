import React, {useState} from 'react';
import {
  View,
  Text,
  TextInput,
  TouchableOpacity,
  Alert,
  ActivityIndicator,
} from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';
import {login} from '../services/api';
import {wsService} from '../services/websocket';

type RootStackParamList = {
  Register: undefined;
  Login: undefined;
  Home: undefined;
};

type Props = NativeStackScreenProps<RootStackParamList, 'Login'>;

export default function LoginScreen({navigation}: Props) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);

  const handleLogin = async () => {
    if (!email.trim() || !password) {
      Alert.alert('Ошибка', 'Заполните все поля');
      return;
    }

    setLoading(true);
    try {
      const data = await login(email.trim(), password);

      await Promise.all([
        AsyncStorage.setItem('token', data.token),
        AsyncStorage.setItem('userId', String(data.id)),
        AsyncStorage.setItem('firstName', data.firstName),
        AsyncStorage.setItem('email', data.email),
      ]);

      await wsService.connect();

      navigation.reset({
        index: 0,
        routes: [{name: 'Home'}],
      });
    } catch (err: unknown) {
      const message = err instanceof Error ? err.message : 'Попробуйте позже';
      Alert.alert(
        'Ошибка авторизации',
        message === 'HTTP 401' ? 'Неверная почта или пароль' : message,
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <View>
      <Text>                             АРЕНДА КЛАДОВКИ</Text>
      <Text />
      <Text>                  Авторизация</Text>
      <Text />
      <Text>Почта</Text>
      <TextInput
        placeholder="Почта"
        keyboardType="email-address"
        autoCapitalize="none"
        value={email}
        onChangeText={setEmail}
      />
      <Text />
      <Text>Пароль</Text>
      <TextInput
        placeholder="Пароль"
        secureTextEntry
        value={password}
        onChangeText={setPassword}
      />
      <Text />

      <TouchableOpacity onPress={handleLogin} disabled={loading}>
        {loading ? <ActivityIndicator /> : <Text>Войти</Text>}
      </TouchableOpacity>
      <Text />

      <TouchableOpacity onPress={() => navigation.navigate('Register')}>
        <Text>Нет аккаунта? Регистрация</Text>
      </TouchableOpacity>
    </View>
  );
}
