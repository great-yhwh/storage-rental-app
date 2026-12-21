import React, {useEffect, useRef, useState} from 'react';
import {Alert, ScrollView, Text, TouchableOpacity, View} from 'react-native';

import AsyncStorage from '@react-native-async-storage/async-storage';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';

import {ExitIcon, NotificationIcon, ProfileScreenProfileIcon} from '../assets/icons';
import BottomNav from '../components/BottomNav';
import ProfileSettingsCard from '../components/ProfileSettingsCard';
import {ProfileStorageCard} from '../components/ProfileStorageCard';
import {ProfileStorageCardSkeleton} from '../components/ProfileStorageCardSkeleton';
import {UserProfileCard} from '../components/UserProfileCard';
import {UserProfileCardSkeleton} from '../components/UserProfileCardSkeleton';
import {SUPPORT_PHONE} from '../config/constants';
import type {RootStackParamList} from '../navigation/AppNavigator';
import {MyRequest, getMe, getMyRequests} from '../services/api';
import {wsService} from '../services/websocket';
import {profileStyles} from '../styles';

type Props = NativeStackScreenProps<RootStackParamList, 'Profile'>;

export default function ProfileScreen({navigation}: Props) {
  const [phone, setPhone] = useState('');
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [loadingProfile, setLoadingProfile] = useState(true);

  const [requests, setRequests] = useState<MyRequest[]>([]);
  const [loadingRequests, setLoadingRequests] = useState(true);
  const [requestsError, setRequestsError] = useState('');

  // Флаг, чтобы отличать первый холодный запуск от повторных переходов по табам
  const isInitialLoad = useRef(true);

  useEffect(() => {
    const loadAll = async () => {
      // Скелетоны показываем ТОЛЬКО при самом первом открытии экрана
      if (isInitialLoad.current) {
        setLoadingProfile(true);
        setLoadingRequests(true);
      }

      // 1. Фоновая загрузка профиля (из Redis)
      try {
        const me = await getMe();
        setPhone(me.phone ?? '');
        setFirstName(me.firstName ?? '');
        setLastName(me.lastName ?? '');
        await AsyncStorage.multiSet([
          ['phone', me.phone ?? ''],
          ['firstName', me.firstName ?? ''],
          ['lastName', me.lastName ?? ''],
        ]);
      } catch {
        const [p, f, l] = await Promise.all([
          AsyncStorage.getItem('phone'),
          AsyncStorage.getItem('firstName'),
          AsyncStorage.getItem('lastName'),
        ]);
        if (p) setPhone(p);
        if (f) setFirstName(f);
        if (l) setLastName(l);
      } finally {
        setLoadingProfile(false);
      }

      // 2. Фоновая загрузка заявок (из Redis)
      setRequestsError('');
      try {
        const data = await getMyRequests();
        setRequests(data);
      } catch (err) {
        if (isInitialLoad.current) {
          setRequests([]);
          setRequestsError(err instanceof Error ? err.message : 'Не удалось загрузить кладовки');
        }
      } finally {
        setLoadingRequests(false);
        isInitialLoad.current = false; // Первый запуск завершен
      }
    };

    return navigation.addListener('focus', loadAll);
  }, [navigation]);

  const handleLogout = async () => {
    wsService.disconnect();
    await AsyncStorage.clear();
    navigation.reset({index: 0, routes: [{name: 'Login'}]});
  };

  const initials = ((firstName?.[0] ?? '') + (lastName?.[0] ?? '')).toUpperCase();
  const fullName = [firstName, lastName].filter(Boolean).join(' ') || 'Пользователь';

  const renderRequests = () => {
    // Скелетон рисуем только если данных еще нет ВООБЩЕ
    if (loadingRequests && requests.length === 0) {
      return (
        <View>
          <ProfileStorageCardSkeleton />
          <ProfileStorageCardSkeleton />
        </View>
      );
    }

    if (requestsError && requests.length === 0) {
      return (
        <View style={profileStyles.emptyBookingsBox}>
          <Text style={profileStyles.emptyBookingsText}>{requestsError}</Text>
        </View>
      );
    }

    if (requests.length === 0) {
      return (
        <View style={profileStyles.emptyBookingsBox}>
          <Text style={profileStyles.emptyBookingsText}>У вас пока нет кладовок</Text>
        </View>
      );
    }

    return requests.map(req => (
      <ProfileStorageCard key={req.id} item={req} onPress={() => navigation.navigate('Bookings')} />
    ));
  };

  return (
    <View style={profileStyles.container}>
      <ScrollView
        contentContainerStyle={profileStyles.scrollContent}
        showsVerticalScrollIndicator={false}>
        {/* Хэдер */}
        <View style={profileStyles.header}>
          <View style={profileStyles.headerLeft}>
            <ProfileScreenProfileIcon width={24} height={24} />
            <Text style={profileStyles.headerTitle}>Профиль</Text>
          </View>

          <TouchableOpacity
            style={profileStyles.notifButton}
            onPress={() => Alert.alert('Уведомления', 'У вас нет новых уведомлений')}
            activeOpacity={0.8}>
            <NotificationIcon width={24} height={24} />
          </TouchableOpacity>
        </View>

        {/* Карточка профиля: скелетон только если имя и телефон еще ни разу не загрузились */}
        {loadingProfile && !phone && !firstName ? (
          <UserProfileCardSkeleton />
        ) : (
          <UserProfileCard
            fullName={fullName}
            phone={phone}
            initials={initials}
            onPressEdit={() => navigation.navigate('EditProfile')}
          />
        )}

        {/* Секция: Мои кладовки */}
        <View style={profileStyles.sectionHeader}>
          <Text style={profileStyles.sectionTitle}>Мои кладовки</Text>
        </View>

        {renderRequests()}

        {/* Карточка настроек */}
        <ProfileSettingsCard
          onPressPayment={() => Alert.alert('Оплата', 'Переход к управлению картами')}
          supportPhone={SUPPORT_PHONE}
        />

        {/* Кнопка выхода */}
        <TouchableOpacity
          style={profileStyles.logoutBtn}
          onPress={handleLogout}
          activeOpacity={0.8}>
          <ExitIcon width={20} height={20} />
          <Text style={profileStyles.logoutBtnText}>Выйти из аккаунта</Text>
        </TouchableOpacity>
      </ScrollView>

      <BottomNav activeTab="Profile" />
    </View>
  );
}
