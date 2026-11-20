import React, {useEffect, useState} from 'react';
import {Alert, ScrollView, Text, TouchableOpacity, View} from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';
import {wsService} from '../services/websocket';
import {profileStyles} from '../styles/profileStyles';
import type {RootStackParamList} from '../navigation/AppNavigator';
import BottomNav from '../components/BottomNav';
import ProfileSettingsCard from '../components/ProfileSettingsCard';

type Props = NativeStackScreenProps<RootStackParamList, 'Profile'>;

export default function ProfileScreen({navigation}: Props) {
  const [phone, setPhone] = useState('');
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');

  useEffect(() => {
    const loadUserData = async () => {
      const storedPhone = (await AsyncStorage.getItem('phone')) ?? '';
      const storedFirstName = (await AsyncStorage.getItem('firstName')) ?? '';
      const storedLastName = (await AsyncStorage.getItem('lastName')) ?? '';

      setPhone(storedPhone);
      setFirstName(storedFirstName);
      setLastName(storedLastName);
    };

    return navigation.addListener('focus', () => {
      loadUserData();
    });
  }, [navigation]);

  const handleLogout = async () => {
    wsService.disconnect();
    await AsyncStorage.clear();
    navigation.reset({index: 0, routes: [{name: 'Login'}]});
  };

  const getInitials = () => {
    const f = firstName ? firstName[0].toUpperCase() : '';
    const l = lastName ? lastName[0].toUpperCase() : '';
    return f + l || 'П';
  };

  const fullName =
    [firstName, lastName].filter(Boolean).join(' ') || 'Пользователь';

  return (
    <View style={profileStyles.container}>
      <ScrollView contentContainerStyle={profileStyles.scrollContent}>
        {/* Хэдер */}
        <View style={profileStyles.header}>
          <Text style={profileStyles.headerTitle}>Профиль</Text>
          <TouchableOpacity
            style={profileStyles.notifButton}
            onPress={() =>
              Alert.alert('Уведомления', 'У вас нет новых уведомлений')
            }>
            <Text style={profileStyles.notifIcon}>🔔</Text>
            <View style={profileStyles.notifBadge} />
          </TouchableOpacity>
        </View>

        {/* Карточка профиля */}
        <View style={profileStyles.userCard}>
          <View style={profileStyles.userInfoRow}>
            <View style={profileStyles.avatarBox}>
              <Text style={profileStyles.avatarText}>{getInitials()}</Text>
            </View>
            <View style={profileStyles.userDetails}>
              <Text style={profileStyles.userName}>{fullName}</Text>
              <Text style={profileStyles.userPhone}>
                {phone || '+7 (___) ___-__-__'}
              </Text>
            </View>
          </View>

          <TouchableOpacity
            style={profileStyles.editProfileBtn}
            onPress={() => navigation.navigate('EditProfile')}>
            <Text style={profileStyles.editProfileBtnText}>🪪 Личные данные</Text>
            <Text style={profileStyles.arrowIcon}>➔</Text>
          </TouchableOpacity>
        </View>

        {/* Мои кладовки */}
        <Text style={profileStyles.sectionTitle}>Мои кладовки</Text>

        <TouchableOpacity style={profileStyles.rentCard}>
          <View style={profileStyles.rentCardLeft}>
            <View style={profileStyles.rentIconBox}>
              <Text>📦</Text>
            </View>
            <View>
              <Text style={profileStyles.rentTitle}>Тестовая, 75</Text>
              <Text style={profileStyles.rentSub}>А-104  2.8 м²</Text>
            </View>
          </View>
          <View style={profileStyles.statusBadgeActive}>
            <Text style={profileStyles.statusTextActive}>Активна</Text>
          </View>
        </TouchableOpacity>

        {/* Карточка настроек*/}
        <ProfileSettingsCard
          onPressPayment={() =>
            Alert.alert('Оплата', 'Переход к управлению картами')
          }
          supportPhone="+7 (900) 000-00-00"
        />

        {/* Кнопка выхода */}
        <TouchableOpacity
          style={profileStyles.logoutBtn}
          onPress={handleLogout}>
          <Text style={profileStyles.logoutBtnText}>🚪 Выйти из аккаунта</Text>
        </TouchableOpacity>
      </ScrollView>

      {/* Нижняя навигация */}
      <BottomNav activeTab="Profile" />
    </View>
  );
}
