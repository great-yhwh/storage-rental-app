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
import {register} from '../services/api';
import {wsService} from '../services/websocket';
import {baseStyles, colors, registerStyles} from '../styles';

type RootStackParamList = {
  Register: undefined;
  Login: undefined;
  Home: undefined;
};

type Props = NativeStackScreenProps<RootStackParamList, 'Register'>;

export default function RegisterScreen({navigation}: Props) {
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [agreeTerms, setAgreeTerms] = useState(true);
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

  const handleRegister = async () => {
    const rawPhone = '+7' + phone.replace(/\D/g, '');

    if (rawPhone.length < 12) {
      Alert.alert('Ошибка', 'Введите корректный номер телефона');
      return;
    }
    if (!password) {
      Alert.alert('Ошибка', 'Введите пароль');
      return;
    }
    if (password.length < 8) {
      Alert.alert('Ошибка', 'Пароль должен содержать не менее 8 символов');
      return;
    }
    if (password !== confirmPassword) {
      Alert.alert('Ошибка', 'Пароли не совпадают');
      return;
    }
    if (!agreeTerms) {
      Alert.alert('Ошибка', 'Необходимо принять условия соглашения');
      return;
    }

    setLoading(true);
    try {
      const data = await register({phone: rawPhone, password});

      await Promise.all([
        AsyncStorage.setItem('token', data.token),
        AsyncStorage.setItem('userId', String(data.id)),
        AsyncStorage.setItem('phone', data.phone),
      ]);

      await wsService.connect();
      navigation.reset({index: 0, routes: [{name: 'Home'}]});
    } catch (err: unknown) {
      const message = err instanceof Error ? err.message : 'Ошибка регистрации';
      Alert.alert('Ошибка', message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={baseStyles.screenContainer}>
      <ScrollView
        contentContainerStyle={registerStyles.scrollContent}
        showsVerticalScrollIndicator={false}>
        {/* Шапка / Логотип */}
        <View style={registerStyles.headerContainer}>
          <Text style={registerStyles.headerTitle}>Аренда кладовки</Text>
        </View>

        {/* Заголовок страницы */}
        <View style={registerStyles.titleBlock}>
          <Text style={registerStyles.heading1}>Регистрация</Text>
          <Text style={registerStyles.subtitle}>
            Создайте аккаунт для быстрого бронирования и доступа к боксам
          </Text>
        </View>

        {/* Карточка с формой */}
        <View style={registerStyles.cardWrapper}>
          <View style={registerStyles.formCard}>
            {/* Поле номера телефона */}
            <View style={registerStyles.fieldGroup}>
              <Text style={baseStyles.label}>НОМЕР ТЕЛЕФОНА</Text>
              <View style={baseStyles.inputBackground}>
                <View style={registerStyles.phonePrefixWrapper}>
                  <Text style={registerStyles.flagText}>🇷🇺</Text>
                  <Text style={registerStyles.codeText}>+7</Text>
                </View>
                <TextInput
                  style={registerStyles.input}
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
            <View style={registerStyles.fieldGroup}>
              <Text style={baseStyles.label}>ПАРОЛЬ</Text>
              <View style={baseStyles.inputBackground}>
                <TextInput
                  style={registerStyles.input}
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
                  style={registerStyles.eyeButton}
                  onPress={() => setShowPassword(!showPassword)}
                  activeOpacity={0.7}>
                  {showPassword ? (
                    <OpenEyeIcon width={20} height={20} />
                  ) : (
                    <ClosedEyeIcon width={20} height={20} />
                  )}
                </TouchableOpacity>
              </View>
            </View>

            {/* Поле повтора пароля */}
            <View style={registerStyles.fieldGroup}>
              <Text style={baseStyles.label}>ПОВТОРИТЕ ПАРОЛЬ</Text>
              <View style={baseStyles.inputBackground}>
                <TextInput
                  style={registerStyles.input}
                  placeholder="••••••••••••"
                  placeholderTextColor="rgba(122, 116, 107, 0.6)"
                  secureTextEntry={!showConfirmPassword}
                  value={confirmPassword}
                  onChangeText={setConfirmPassword}
                  autoCapitalize="none"
                  autoCorrect={false}
                  keyboardType="ascii-capable"
                />
                <TouchableOpacity
                  style={registerStyles.eyeButton}
                  onPress={() => setShowConfirmPassword(!showConfirmPassword)}
                  activeOpacity={0.7}>
                  {showConfirmPassword ? (
                    <OpenEyeIcon width={20} height={20} />
                  ) : (
                    <ClosedEyeIcon width={20} height={20} />
                  )}
                </TouchableOpacity>
              </View>
            </View>

            {/* Оферта и чекбокс */}
            <TouchableOpacity
              style={registerStyles.termsContainer}
              activeOpacity={0.8}
              onPress={() => setAgreeTerms(!agreeTerms)}>
              <View style={[registerStyles.checkbox, agreeTerms && registerStyles.checkboxChecked]}>
                {agreeTerms && <Text style={registerStyles.checkboxCheckmark}>✓</Text>}
              </View>
              <Text style={registerStyles.termsText}>
                Нажимая «Зарегистрироваться», вы принимаете условия оферты и политики
                конфиденциальности
              </Text>
            </TouchableOpacity>

            {/* Кнопка регистрации */}
            <View style={registerStyles.submitButtonWrapper}>
              <TouchableOpacity
                style={baseStyles.buttonPrimary}
                onPress={handleRegister}
                disabled={loading}
                activeOpacity={0.85}>
                {loading ? (
                  <ActivityIndicator color={colors.textMain} />
                ) : (
                  <Text style={baseStyles.buttonPrimaryText}>Зарегистрироваться</Text>
                )}
              </TouchableOpacity>
            </View>
          </View>
        </View>

        {/* Футер */}
        <View style={registerStyles.footerRow}>
          <Text style={registerStyles.footerText}>Уже есть аккаунт?</Text>
          <TouchableOpacity onPress={() => navigation.navigate('Login')}>
            <Text style={registerStyles.linkText}>Войти</Text>
          </TouchableOpacity>
        </View>
      </ScrollView>
    </View>
  );
}
