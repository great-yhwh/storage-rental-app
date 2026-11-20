import React, {useEffect, useState} from 'react';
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
import {updateProfile} from '../services/api';
import {baseStyles} from '../styles/base';
import {profileStyles} from '../styles/profileStyles';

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
    const loadStoredData = async () => {
      setFirstName((await AsyncStorage.getItem('firstName')) ?? '');
      setLastName((await AsyncStorage.getItem('lastName')) ?? '');
      setEmail((await AsyncStorage.getItem('email')) ?? '');
    };
    loadStoredData();
  }, []);

  const handleSave = async () => {
    setLoading(true);
    try {
      const res = await updateProfile({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        email: email.trim(),
      });

      // Обновляем локальное хранилище
      await Promise.all([
        AsyncStorage.setItem('firstName', res.firstName ?? ''),
        AsyncStorage.setItem('lastName', res.lastName ?? ''),
        AsyncStorage.setItem('email', res.email ?? ''),
      ]);

      Alert.alert('Успех', 'Данные профиля обновлены');
      navigation.goBack();
    } catch (err: unknown) {
      const msg =
        err instanceof Error ? err.message : 'Не удалось сохранить данные';
      Alert.alert('Ошибка', msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={baseStyles.screenContainer}>
      <ScrollView contentContainerStyle={profileStyles.scrollContent}>
        {/* Кнопка "Назад" */}
        <TouchableOpacity
          style={profileStyles.backButton}
          onPress={() => navigation.goBack()}>
          <Text style={profileStyles.backButtonText}>← Назад</Text>
        </TouchableOpacity>

        <Text style={profileStyles.headerTitle}>Личные данные</Text>

        <View style={[baseStyles.card, profileStyles.editFormCard]}>
          {/* Имя */}
          <View>
            <Text style={baseStyles.label}>ИМЯ</Text>
            <View style={baseStyles.inputBackground}>
              <TextInput
                style={{
                  flex: 1,
                  fontSize: 16,
                  fontWeight: '600',
                  color: '#2D2926',
                }}
                placeholder="Имя"
                placeholderTextColor="rgba(122, 116, 107, 0.6)"
                value={firstName}
                onChangeText={setFirstName}
              />
            </View>
          </View>

          {/* Фамилия */}
          <View>
            <Text style={baseStyles.label}>ФАМИЛИЯ</Text>
            <View style={baseStyles.inputBackground}>
              <TextInput
                style={{
                  flex: 1,
                  fontSize: 16,
                  fontWeight: '600',
                  color: '#2D2926',
                }}
                placeholder="Фамилия"
                placeholderTextColor="rgba(122, 116, 107, 0.6)"
                value={lastName}
                onChangeText={setLastName}
              />
            </View>
          </View>

          {/* Email */}
          <View>
            <Text style={baseStyles.label}>ЭЛЕКТРОННАЯ ПОЧТА</Text>
            <View style={baseStyles.inputBackground}>
              <TextInput
                style={{
                  flex: 1,
                  fontSize: 16,
                  fontWeight: '600',
                  color: '#2D2926',
                }}
                placeholder="email@domain.com"
                placeholderTextColor="rgba(122, 116, 107, 0.6)"
                keyboardType="email-address"
                autoCapitalize="none"
                value={email}
                onChangeText={setEmail}
              />
            </View>
          </View>

          {/* Кнопка "Сохранить" */}
          <TouchableOpacity
            style={[baseStyles.buttonPrimary, {marginTop: 10}]}
            onPress={handleSave}
            disabled={loading}>
            {loading ? (
              <ActivityIndicator color="#2D2926" />
            ) : (
              <Text style={baseStyles.buttonPrimaryText}>Сохранить</Text>
            )}
          </TouchableOpacity>
        </View>
      </ScrollView>
    </View>
  );
}
