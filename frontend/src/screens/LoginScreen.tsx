import React, {useState} from 'react';
import {
  ActivityIndicator,
  Alert,
  ScrollView,
  Text,
  TextInput,
  TouchableOpacity,
  View,
} from 'react-native';

import AsyncStorage from '@react-native-async-storage/async-storage';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';

import ClosedEyeIcon from '../assets/icons/closedEye.svg';
// Импорт SVG-иконок глаза
import OpenEyeIcon from '../assets/icons/openEye.svg';
import {login} from '../services/api';
import {wsService} from '../services/websocket';
import {baseStyles, colors, loginStyles} from '../styles';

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
    if (d.startsWith('8') || d.startsWith('7')) {
      d = d.slice(1);
    }
    d = d.slice(0, 10);

    let out = '';
    if (d.length > 0) {
      out += '(' + d.slice(0, 3);
    }
    if (d.length >= 3) {
      out += ') ' + d.slice(3, 6);
    }
    if (d.length >= 6) {
      out += '-' + d.slice(6, 8);
    }
    if (d.length >= 8) {
      out += '-' + d.slice(8, 10);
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
      <ScrollView
        contentContainerStyle={loginStyles.container}
        showsVerticalScrollIndicator={false}>
        {/* Шапка / Заголовок сервиса */}
        <View style={loginStyles.headerContainer}>
          <Text style={loginStyles.headerTitle}>Аренда кладовки</Text>
        </View>

        {/* Заголовок страницы */}
        <View style={loginStyles.titleBlock}>
          <Text style={loginStyles.heading1}>Авторизация</Text>
          <Text style={loginStyles.subtitle}>
            Войдите в личный кабинет для управления вашими кладовками и бронированиями
          </Text>
        </View>

        {/* Карточка формы */}
        <View style={loginStyles.cardWrapper}>
          <View style={loginStyles.formCard}>
            {/* Поле номера телефона */}
            <View style={loginStyles.fieldGroup}>
              <Text style={baseStyles.label}>НОМЕР ТЕЛЕФОНА</Text>
              <View style={baseStyles.inputBackground}>
                <View style={loginStyles.phonePrefixWrapper}>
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

            {/* Поле пароля */}
            <View style={loginStyles.fieldGroup}>
              <Text style={baseStyles.label}>ПАРОЛЬ</Text>
              <View style={[baseStyles.inputBackground, loginStyles.passwordInputContainer]}>
                <TextInput
                  style={loginStyles.input}
                  placeholder="••••••••••••"
                  placeholderTextColor="rgba(122, 116, 107, 0.6)"
                  secureTextEntry={!showPassword}
                  value={password}
                  onChangeText={setPassword}
                  autoCapitalize="none"
                  autoCorrect={false}
                  keyboardType="ascii-capable"
                />
                <TouchableOpacity
                  style={loginStyles.eyeButton}
                  onPress={() => setShowPassword(!showPassword)}
                  activeOpacity={0.7}>
                  {showPassword ? (
                    <OpenEyeIcon width={20} height={20} />
                  ) : (
                    <ClosedEyeIcon width={20} height={20} />
                  )}
                </TouchableOpacity>
              </View>

              {/* Забыли пароль */}
              <TouchableOpacity style={loginStyles.forgotPasswordWrapper} activeOpacity={0.7}>
                <Text style={loginStyles.forgotPasswordText}>ЗАБЫЛИ ПАРОЛЬ?</Text>
              </TouchableOpacity>
            </View>

            {/* Кнопка Войти */}
            <View style={loginStyles.submitButtonWrapper}>
              <TouchableOpacity
                style={baseStyles.buttonPrimary}
                onPress={handleLogin}
                disabled={loading}
                activeOpacity={0.85}>
                {loading ? (
                  <ActivityIndicator color={colors.textMain} />
                ) : (
                  <Text style={baseStyles.buttonPrimaryText}>Войти</Text>
                )}
              </TouchableOpacity>
            </View>
          </View>
        </View>

        {/* Футер */}
        <View style={loginStyles.footerRow}>
          <Text style={loginStyles.footerText}>Нет аккаунта?</Text>
          <TouchableOpacity onPress={() => navigation.navigate('Register')} activeOpacity={0.7}>
            <Text style={loginStyles.registerLink}>Зарегистрироваться</Text>
          </TouchableOpacity>
        </View>
      </ScrollView>
    </View>
  );
}
