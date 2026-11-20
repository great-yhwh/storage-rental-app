import React, {useState} from 'react';
import {
  Alert,
  Text,
  TextInput,
  TouchableOpacity,
  ScrollView,
  View,
  ActivityIndicator,
} from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';
import {register} from '../services/api';
import {wsService} from '../services/websocket';
import {baseStyles} from '../styles/base';
import {registerStyles} from '../styles/registerStyles';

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
    if (password !== confirmPassword) {
      Alert.alert('Ошибка', 'Пароли не совпадают');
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
      <ScrollView contentContainerStyle={registerStyles.scrollContent}>
        <Text style={registerStyles.headerTitle}>Аренда кладовки</Text>

        <View style={registerStyles.titleBlock}>
          <Text style={registerStyles.heading1}>Регистрация</Text>
          <Text style={registerStyles.subtitle}>
            Создайте аккаунт для быстрого бронирования и доступа к боксам
          </Text>
        </View>

        <View style={[baseStyles.card, registerStyles.formCard]}>
          {/* Поле номера телефона */}
          <View style={registerStyles.fieldGroup}>
            <Text style={baseStyles.label}>НОМЕР ТЕЛЕФОНА</Text>
            <View style={baseStyles.inputBackground}>
              <View style={registerStyles.phonePrefix}>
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
                placeholder=" "
                placeholderTextColor="rgba(122, 116, 107, 0.6)"
                secureTextEntry={!showPassword}
                value={password}
                onChangeText={setPassword}
              />
              <TouchableOpacity
                style={registerStyles.eyeButton}
                onPress={() => setShowPassword(!showPassword)}>
                <Text style={registerStyles.eyeText}>
                  {showPassword ? 'Скрыть' : 'Показать'}
                </Text>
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
              />
              <TouchableOpacity
                style={registerStyles.eyeButton}
                onPress={() => setShowConfirmPassword(!showConfirmPassword)}>
                <Text style={registerStyles.eyeText}>
                  {showConfirmPassword ? 'Скрыть' : 'Показать'}
                </Text>
              </TouchableOpacity>
            </View>
          </View>

          {/* Оферта */}
          <View style={registerStyles.termsContainer}>
            <View style={registerStyles.checkbox} />
            <Text style={registerStyles.termsText}>
              Нажимая «Зарегистрироваться», вы принимаете условия оферты и
              политики конфиденциальности
            </Text>
          </View>

          {/* Кнопка регистрации */}
          <TouchableOpacity
            style={baseStyles.buttonPrimary}
            onPress={handleRegister}
            disabled={loading}>
            {loading ? (
              <ActivityIndicator color="#2D2926" />
            ) : (
              <Text style={baseStyles.buttonPrimaryText}>
                Зарегистрироваться
              </Text>
            )}
          </TouchableOpacity>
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
