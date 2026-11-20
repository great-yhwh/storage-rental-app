import React, {useState} from 'react';
import {
  View,
  Text,
  TextInput,
  TouchableOpacity,
  Alert,
  ActivityIndicator,
  ScrollView,
} from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';
import {login} from '../services/api';
import {wsService} from '../services/websocket';
import {baseStyles} from '../styles/base';
import {loginStyles} from '../styles/loginStyles';

type RootStackParamList = {
  Register: undefined;
  Login: undefined;
  Home: undefined;
};

type Props = NativeStackScreenProps<RootStackParamList, 'Login'>;

export default function LoginScreen({navigation}: Props) {
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);

  const formatPhone = (text: string): string => {
    let d = text.replace(/\D/g, '');
    if (d.startsWith('8')) {
      d = '7' + d.slice(1);
    }
    if (!d.startsWith('7') && d.length > 0) {
      d = '7' + d;
    }
    d = d.slice(0, 11);

    let out = '';
    if (d.length > 1) {
      out += '(' + d.slice(1, 4);
    }
    if (d.length > 4) {
      out += ') ' + d.slice(4, 7);
    }
    if (d.length > 7) {
      out += '-' + d.slice(7, 9);
    }
    if (d.length > 9) {
      out += '-' + d.slice(9, 11);
    }
    return out;
  };

  const handleLogin = async () => {
    const rawPhone = '+7' + phone.replace(/\D/g, '');

    if (rawPhone.length < 12 || !password) {
      Alert.alert('Ошибка', 'Заполните телефон и пароль');
      return;
    }

    setLoading(true);
    try {
      const data = await login(rawPhone, password);

      await Promise.all([
        AsyncStorage.setItem('token', data.token),
        AsyncStorage.setItem('userId', String(data.id)),
        AsyncStorage.setItem('phone', data.phone),
      ]);

      await wsService.connect();
      navigation.reset({index: 0, routes: [{name: 'Home'}]});
    } catch (err: unknown) {
      const message = err instanceof Error ? err.message : 'Попробуйте позже';
      Alert.alert(
        'Ошибка авторизации',
        message === 'HTTP 401' ? 'Неверный номер телефона или пароль' : message,
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={baseStyles.screenContainer}>
      <ScrollView contentContainerStyle={loginStyles.container}>
        <Text style={loginStyles.headerTitle}>Аренда кладовок</Text>

        <View style={loginStyles.titleBlock}>
          <Text style={loginStyles.heading1}>Авторизация</Text>
          <Text style={loginStyles.subtitle}>
            Войдите в личный кабинет для управления вашими кладовками и
            бронированиями
          </Text>
        </View>

        <View style={[baseStyles.card, loginStyles.formCard]}>
          {/* Номер телефона */}
          <View style={loginStyles.fieldGroup}>
            <Text style={baseStyles.label}>НОМЕР ТЕЛЕФОНА</Text>
            <View style={baseStyles.inputBackground}>
              <View style={loginStyles.phonePrefix}>
                <Text style={loginStyles.flagText}>🇷🇺</Text>
                <Text style={loginStyles.codeText}>+7</Text>
              </View>
              <TextInput
                style={loginStyles.input}
                placeholder="(___) ___-__-__"
                placeholderTextColor="rgba(122, 116, 107, 0.6)"
                keyboardType="phone-pad"
                value={phone}
                onChangeText={text => setPhone(formatPhone(text))}
                maxLength={15}
              />
            </View>
          </View>

          {/* Пароль */}
          <View style={loginStyles.fieldGroup}>
            <Text style={baseStyles.label}>ПАРОЛЬ</Text>
            <View
              style={[
                baseStyles.inputBackground,
                loginStyles.passwordInputContainer,
              ]}>
              <TextInput
                style={loginStyles.input}
                placeholder=" "
                placeholderTextColor="rgba(122, 116, 107, 0.6)"
                secureTextEntry={!showPassword}
                value={password}
                onChangeText={setPassword}
              />
              <TouchableOpacity
                style={loginStyles.eyeButton}
                onPress={() => setShowPassword(!showPassword)}>
                <Text style={loginStyles.eyeText}>
                  {showPassword ? 'Скрыть' : 'Показать'}
                </Text>
              </TouchableOpacity>
            </View>
          </View>

          {/* Забыли пароль */}
          <TouchableOpacity style={loginStyles.forgotPasswordWrapper}>
            <Text style={loginStyles.forgotPasswordText}>ЗАБЫЛИ ПАРОЛЬ?</Text>
          </TouchableOpacity>

          {/* Войти */}
          <TouchableOpacity
            style={baseStyles.buttonPrimary}
            onPress={handleLogin}
            disabled={loading}>
            {loading ? (
              <ActivityIndicator color="#2D2926" />
            ) : (
              <Text style={baseStyles.buttonPrimaryText}>Войти</Text>
            )}
          </TouchableOpacity>
        </View>

        {/* Футер */}
        <View style={loginStyles.footerRow}>
          <Text style={loginStyles.footerText}>Нет аккаунта?</Text>
          <TouchableOpacity onPress={() => navigation.navigate('Register')}>
            <Text style={loginStyles.registerLink}> Зарегистрироваться</Text>
          </TouchableOpacity>
        </View>
      </ScrollView>
    </View>
  );
}
