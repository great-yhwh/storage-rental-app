import React, {useEffect, useState, useCallback} from 'react';
import {
  View,
  Text,
  FlatList,
  TouchableOpacity,
  ActivityIndicator,
} from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';
import {getAvailableUnits, type StorageUnit} from '../services/api';
import {wsService} from '../services/websocket';

type RootStackParamList = {
  Register: undefined;
  Login: undefined;
  Home: undefined;
};

type Props = NativeStackScreenProps<RootStackParamList, 'Home'>;

interface AddressCard {
  addressId: string;
  city: string;
  street: string;
  building: string;
  structure: string;
  freeUnits: number;
}

function groupByAddress(units: StorageUnit[]): AddressCard[] {
  const map: Record<string, AddressCard> = {};
  units.forEach(u => {
    const a = u.address;
    if (!a) {return;}
    const key = String(a.id);
    if (!map[key]) {
      map[key] = {
        addressId: key,
        city: a.city ?? '',
        street: a.street ?? '',
        building: a.building ?? '',
        structure: a.structure ?? '',
        freeUnits: 0,
      };
    }
    map[key].freeUnits += 1;
  });
  return Object.values(map);
}

export default function HomeScreen({navigation}: Props) {
  const [userName, setUserName] = useState('');
  const [addresses, setAddresses] = useState<AddressCard[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const units = await getAvailableUnits();
      setAddresses(groupByAddress(units));
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Неизвестная ошибка';
      setError(msg);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    AsyncStorage.getItem('firstName').then(n => n && setUserName(n));
    loadData();

    const unsubscribe = wsService.onMessage(data => {
      if (data?.type === 'STORAGE_UPDATE') {
        loadData();
      }
    });

    return () => {
      unsubscribe();
    };
  }, [loadData]);

  const handleLogout = async () => {
    wsService.disconnect();
    await AsyncStorage.clear();
    navigation.reset({index: 0, routes: [{name: 'Login'}]});
  };

  if (loading) {
    return (
      <View>
        <ActivityIndicator size="large" />
        <Text>Загрузка...</Text>
      </View>
    );
  }

  return (
    <View>
      <Text>----------------------------</Text>
      <Text> АРЕНДА КЛАДОВКИ</Text>
      <Text>-----------------------------</Text>
      <Text />

      <TouchableOpacity onPress={handleLogout}>
        <Text>[ Выйти ]</Text>
      </TouchableOpacity>

      <Text />
      <Text>--- Наши адреса ---</Text>
      <Text />

      {error ? (
        <View>
          <Text>Ошибка: {error}</Text>
          <TouchableOpacity onPress={loadData}>
            <Text>[ Повторить ]</Text>
          </TouchableOpacity>
        </View>
      ) : addresses.length === 0 ? (
        <Text>Свободных кладовок пока нет.</Text>
      ) : (
        <FlatList
          data={addresses}
          keyExtractor={item => item.addressId}
          renderItem={({item}) => (
            <TouchableOpacity
              onPress={() => {
                // TODO: navigation.navigate('StorageList', { addressId })
              }}>
              <Text>───────────────────────</Text>
              <Text>Город: {item.city}</Text>
              <Text>
                Адрес: {item.street}, {item.building}
                {item.structure ? `, стр. ${item.structure}` : ''}
              </Text>
              <Text>Свободно: {item.freeUnits} кладовок</Text>
            </TouchableOpacity>
          )}
        />
      )}
    </View>
  );
}
