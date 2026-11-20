import React, {useEffect, useState, useCallback} from 'react';
import {
  View,
  Text,
  FlatList,
  ActivityIndicator,
  TouchableOpacity,
} from 'react-native';
import {getAvailableUnits, type StorageUnit} from '../services/api';
import {wsService} from '../services/websocket';
import {homeStyles} from '../styles/homeStyles';
import BottomNav from '../components/BottomNav';
import SearchBar from '../components/SearchBar';
import AddressCardItem, {AddressCardData} from '../components/AddressCardItem';


function groupByAddress(units: StorageUnit[]): AddressCardData[] {
  const map: Record<string, AddressCardData> = {};

  units.forEach(u => {
    const a = u.address as any;
    if (!a) {return;}

    const key = String(a.id);
    if (!map[key]) {
      map[key] = {
        addressId: key,
        city: a.city ?? '',
        street: a.street ?? '',
        building: a.building ?? a.block ?? '',
        structure: a.structure ?? a.stroenie ?? '',
        totalUnits: 0,
        freeUnits: 0,
        sizes: [],
      };
    }

    // Считаем свободные и общие боксы
    map[key].totalUnits += 1;
    if (u.isPublished) {
      map[key].freeUnits += 1;
    }

    // Группировка по площади (area)
    const sizeEntry = map[key].sizes.find(s => s.area === u.area);
    if (sizeEntry) {
      sizeEntry.count += 1;
    } else {
      map[key].sizes.push({area: u.area, count: 1});
    }
  });

  // Сортируем площади по возрастанию для красивого отображения
  Object.values(map).forEach(item => {
    item.sizes.sort((a, b) => a.area - b.area);
  });

  return Object.values(map);
}

export default function HomeScreen() {
  const [addresses, setAddresses] = useState<AddressCardData[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [searchQuery, setSearchQuery] = useState('');

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const units = await getAvailableUnits();
      const grouped = groupByAddress(units);
      setAddresses(grouped);
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Неизвестная ошибка';
      setError(msg);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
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
// Фильтрация по адресу
  const filteredAddresses = addresses.filter(item => {
    const fullAddress =
      `${item.city} ${item.street} ${item.building}`.toLowerCase();
    return fullAddress.includes(searchQuery.toLowerCase());
  });

  if (loading) {
    return (
      <View
        style={[
          homeStyles.container,
          // eslint-disable-next-line react-native/no-inline-styles
          {justifyContent: 'center', alignItems: 'center'},
        ]}>
        <ActivityIndicator size="large" color="#463C2C" />
        {/* eslint-disable-next-line react-native/no-inline-styles */}
        <Text style={{marginTop: 8, color: '#7A746B'}}>Загрузка...</Text>
      </View>
    );
  }

  return (
    <View style={homeStyles.container}>
      {/* Шапка */}
      <View style={homeStyles.header}>
        <View style={homeStyles.titleRow}>
          <Text style={homeStyles.headerTitle}>Аренда кладовки</Text>
        </View>

        {/* Поиск */}
        <SearchBar value={searchQuery} onChangeText={setSearchQuery} />
      </View>

      {/* Список объектов */}
      {error ? (
        // eslint-disable-next-line react-native/no-inline-styles
        <View style={{padding: 20, alignItems: 'center'}}>
          {/* eslint-disable-next-line react-native/no-inline-styles */}
          <Text style={{color: 'red'}}>Ошибка: {error}</Text>
          {/* eslint-disable-next-line react-native/no-inline-styles */}
          <TouchableOpacity onPress={loadData} style={{marginTop: 10}}>
            {/* eslint-disable-next-line react-native/no-inline-styles */}
            <Text style={{color: '#463C2C', fontWeight: 'bold'}}>
              [ Повторить ]
            </Text>
          </TouchableOpacity>
        </View>
      ) : filteredAddresses.length === 0 ? (
        <Text style={homeStyles.emptyText}>Свободных кладовок пока нет.</Text>
      ) : (
        <FlatList
          data={filteredAddresses}
          keyExtractor={item => item.addressId}
          contentContainerStyle={homeStyles.listContent}
          renderItem={({item}) => (
            <AddressCardItem
              item={item}
              onPress={() => {
                // TODO: Переход на экран деталей склада
                console.log('Выбран склад по адресу:', item.street);
              }}
            />
          )}
        />
      )}

      {/* Нижняя навигация */}
      <BottomNav activeTab="Home" />
    </View>
  );
}
