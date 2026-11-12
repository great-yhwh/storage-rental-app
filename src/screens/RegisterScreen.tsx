import React, {useState} from 'react';
import {
  Alert,
  Text,
  TextInput,
  TouchableOpacity,
  ScrollView,
} from 'react-native';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';
import {register} from '../services/api';

type RootStackParamList = {
  Register: undefined;
  Login: undefined;
  Home: undefined;
};

type Props = NativeStackScreenProps<RootStackParamList, 'Register'>;

export default function RegisterScreen({navigation}: Props) {
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');

  const handleRegister = async () => {
    if (password !== confirmPassword) {
      Alert.alert('Пароли не совпадают');
      return;
    }
    try {
      await register({firstName, lastName, phone, email, password});
      navigation.navigate('Login');
    } catch (err) {
      console.error(err);
      Alert.alert('Ошибка регистрации');
    }
  };

  const formatPhone = (text: string): string => {
    let d = text.replace(/\D/g, '');

    if (d.startsWith('8')) {d = '7' + d.slice(1);}
    if (!d.startsWith('7') && d.length > 0) {d = '7' + d;}
    d = d.slice(0, 11);

    let out = '+7';
    if (d.length > 1) {out += ' (' + d.slice(1, 4);}
    if (d.length > 4) {out += ') ' + d.slice(4, 7);}
    if (d.length > 7) {out += '-' + d.slice(7, 9);}
    if (d.length > 9) {out += '-' + d.slice(9, 11);}

    return out;
  };

  return (
    <ScrollView>
      <Text>                       АРЕНДА КЛАДОВКИ</Text>
      <Text />
      <Text>                Регистрация</Text>
      <Text />
      <Text />
      <Text>Ваше Имя</Text>
      <TextInput
        placeholder="Имя"
        value={firstName}
        onChangeText={setFirstName}
      />
      <Text />
      <Text>Ваше фамилия</Text>
      <TextInput
        placeholder="Фамилия"
        value={lastName}
        onChangeText={setLastName}
      />
      <Text />
      <Text>Номер телефона</Text>
      <TextInput
        placeholder="+7 (___) ___-__-__"
        keyboardType="phone-pad"
        value={phone}
        onChangeText={text => setPhone(formatPhone(text))}
        maxLength={18}
      />
      <Text />
      <Text>Ваша почта</Text>
      <TextInput
        placeholder="Email"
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
      <Text>Повторите пароль</Text>
      <TextInput
        placeholder="Подтверждение пароля"
        secureTextEntry
        value={confirmPassword}
        onChangeText={setConfirmPassword}
      />
      <Text />
      <Text>
        Нажимая «Зарегистрироваться», вы принимаете условия оферты и политики
        конфиденциальности
      </Text>
      <Text />
      <TouchableOpacity onPress={handleRegister}>
        <Text>Зарегистрироваться</Text>
      </TouchableOpacity>
      <Text />
      <Text>
        Уже есть аккаунт?
        <TouchableOpacity onPress={() => navigation.navigate('Login')}>
          <Text>Войти</Text>
        </TouchableOpacity>
      </Text>
    </ScrollView>
  );
}
