import React, {useEffect, useState} from 'react';
import {
  ActivityIndicator,
  Alert,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  View,
} from 'react-native';

import AsyncStorage from '@react-native-async-storage/async-storage';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';

import {getMe, updateProfile} from '../services/api';
import {baseStyles, colors, fonts, profileStyles} from '../styles';

type RootStackParamList = {
  Register: undefined;
  Login: undefined;
  Home: undefined;
  Profile: undefined;
  EditProfile: undefined;
};

type Props = NativeStackScreenProps<RootStackParamList, 'EditProfile'>;

export default function EditProfileScreen({navigation}: Props) {
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const loadProfile = async () => {
      try {
        const me = await getMe();
        setFirstName(me.firstName ?? '');
        setLastName(me.lastName ?? '');
        setEmail(me.email ?? '');
      } catch {
        // фоллбэк на локальный кэш, если бэк недоступен
        const [f, l, e] = await Promise.all([
          AsyncStorage.getItem('firstName'),
          AsyncStorage.getItem('lastName'),
          AsyncStorage.getItem('email'),
        ]);
        setFirstName(f ?? '');
        setLastName(l ?? '');
        setEmail(e ?? '');
      }
    };
    loadProfile();
  }, []);

  const handleSave = async () => {
    setLoading(true);
    try {
      const res = await updateProfile({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        email: email.trim(),
      });

      await Promise.all([
        AsyncStorage.setItem('firstName', res.firstName ?? ''),
        AsyncStorage.setItem('lastName', res.lastName ?? ''),
        AsyncStorage.setItem('email', res.email ?? ''),
      ]);

      Alert.alert('Успех', 'Данные профиля обновлены');
      navigation.goBack();
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Не удалось сохранить данные';
      Alert.alert('Ошибка', msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={baseStyles.screenContainer}>
      <ScrollView contentContainerStyle={profileStyles.scrollContent}>
        {/* Назад */}
        <TouchableOpacity
          style={styles.backRow}
          onPress={() => navigation.goBack()}
          activeOpacity={0.7}>
          <Text style={styles.backText}>← Назад</Text>
        </TouchableOpacity>

        <Text style={styles.pageTitle}>Личные данные</Text>

        <View style={baseStyles.card}>
          {/* Имя */}
          <View style={styles.fieldGroup}>
            <Text style={baseStyles.label}>ИМЯ</Text>
            <View style={baseStyles.inputBackground}>
              <TextInput
                style={styles.input}
                placeholder="Имя"
                placeholderTextColor={colors.placeholder}
                value={firstName}
                onChangeText={setFirstName}
              />
            </View>
          </View>

          {/* Фамилия */}
          <View style={styles.fieldGroup}>
            <Text style={baseStyles.label}>ФАМИЛИЯ</Text>
            <View style={baseStyles.inputBackground}>
              <TextInput
                style={styles.input}
                placeholder="Фамилия"
                placeholderTextColor={colors.placeholder}
                value={lastName}
                onChangeText={setLastName}
              />
            </View>
          </View>

          {/* Email */}
          <View style={styles.fieldGroup}>
            <Text style={baseStyles.label}>ЭЛЕКТРОННАЯ ПОЧТА</Text>
            <View style={baseStyles.inputBackground}>
              <TextInput
                style={styles.input}
                placeholder="email@domain.com"
                placeholderTextColor={colors.placeholder}
                keyboardType="email-address"
                autoCapitalize="none"
                value={email}
                onChangeText={setEmail}
              />
            </View>
          </View>

          {/* Сохранить */}
          <TouchableOpacity
            style={[
              baseStyles.buttonPrimary,
              styles.saveButton,
              loading && styles.saveButtonDisabled,
            ]}
            onPress={handleSave}
            disabled={loading}>
            {loading ? (
              <ActivityIndicator color={colors.textMain} />
            ) : (
              <Text style={baseStyles.buttonPrimaryText}>Сохранить</Text>
            )}
          </TouchableOpacity>
        </View>
      </ScrollView>
    </View>
  );
}

// Локальные стили — только то, чего нет в baseStyles/profileStyles.
// Layout-специфика конкретно этого экрана, не общая.
const styles = StyleSheet.create({
  backRow: {
    paddingVertical: 12,
  },
  backText: {
    fontFamily: fonts.medium,
    fontSize: 14,
    color: colors.textHeader,
  },
  pageTitle: {
    fontFamily: fonts.bold,
    fontSize: 24,
    lineHeight: 32,
    fontWeight: '700',
    letterSpacing: -0.6,
    color: colors.textHeader,
    marginBottom: 16,
  },
  fieldGroup: {
    marginBottom: 16,
  },
  input: {
    flex: 1,
    fontSize: 14,
    fontFamily: fonts.regular,
    color: colors.textMain,
    padding: 0,
  },
  saveButton: {
    marginTop: 8,
  },
  saveButtonDisabled: {
    opacity: 0.5,
  },
});
