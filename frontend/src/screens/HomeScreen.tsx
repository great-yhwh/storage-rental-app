import React, {useCallback, useEffect, useState} from 'react';
import {FlatList, ScrollView, Text, TouchableOpacity, View} from 'react-native';

import {useNavigation} from '@react-navigation/native';
import type {NativeStackNavigationProp} from '@react-navigation/native-stack';

import HomeScreenHomeIcon from '../assets/icons/homeScreenHome.svg';
import AddressCardItem, {AddressCardData} from '../components/AddressCardItem';
import {AddressCardSkeleton} from '../components/AddressCardSkeleton';
import BottomNav from '../components/BottomNav';
import SearchBar from '../components/SearchBar';
import type {RootStackParamList} from '../navigation/AppNavigator';
import {type StorageUnit, getAvailableUnits, getFullImageUrl} from '../services/api';
import {wsService} from '../services/websocket';
import {homeStyles} from '../styles';

function groupByAddress(units: StorageUnit[]): AddressCardData[] {
  const map: Record<string, AddressCardData> = {};

  units.forEach(u => {
    const a = u.address as any;
    if (!a) {
      return;
    }

    const key = String(a.id);
    if (!map[key]) {
      const addressPhoto = a.media?.[0]?.fileUrl;
      const unitPhoto = (u as any).media?.[0]?.fileUrl;
      const rawCover = addressPhoto || unitPhoto;

      map[key] = {
        addressId: key,
        city: a.city ?? '',
        street: a.street ?? '',
        building: a.building ?? a.block ?? '',
        structure: a.structure ?? a.stroenie ?? '',
        imageUrl: rawCover ? getFullImageUrl(rawCover) || undefined : undefined,
        totalUnits: 0,
        freeUnits: 0,
        sizes: [],
      };
    }

    if (!map[key].imageUrl && (u as any).media?.[0]?.fileUrl) {
      map[key].imageUrl = getFullImageUrl((u as any).media[0].fileUrl) || undefined;
    }

    map[key].totalUnits += 1;
    if (u.isPublished) {
      map[key].freeUnits += 1;
    }

    const sizeEntry = map[key].sizes.find(s => s.area === u.area);
    if (sizeEntry) {
      sizeEntry.count += 1;
    } else {
      map[key].sizes.push({area: u.area, count: 1});
    }
  });

  Object.values(map).forEach(item => {
    item.sizes.sort((a, b) => a.area - b.area);
  });

  return Object.values(map);
}

export default function HomeScreen() {
  const navigation = useNavigation<NativeStackNavigationProp<RootStackParamList>>();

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

  const filteredAddresses = addresses.filter(item => {
    const fullAddress = `${item.city} ${item.street} ${item.building}`.toLowerCase();
    return fullAddress.includes(searchQuery.toLowerCase());
  });

  return (
    <View style={homeStyles.container}>
      {/* Шапка с поиском всегда на месте (UX не прыгает) */}
      <View style={homeStyles.header}>
        <View style={homeStyles.titleRow}>
          <View
            style={{
              width: 24,
              height: 24,
              marginRight: 10,
              justifyContent: 'center',
              alignItems: 'center',
            }}>
            <HomeScreenHomeIcon width={24} height={24} />
          </View>
          <Text style={homeStyles.headerTitle}>Аренда кладовки</Text>
        </View>

        <SearchBar value={searchQuery} onChangeText={setSearchQuery} />
      </View>

      {/* Контентная часть */}
      {loading ? (
        // ВМЕСТО СПИННЕРА: мерцающие карточки складов
        <ScrollView
          contentContainerStyle={homeStyles.listContent}
          showsVerticalScrollIndicator={false}>
          <AddressCardSkeleton />
          <AddressCardSkeleton />
        </ScrollView>
      ) : error ? (
        <View style={homeStyles.errorContainer}>
          <Text style={homeStyles.errorText}>Ошибка: {error}</Text>
          <TouchableOpacity onPress={loadData} style={homeStyles.retryButton}>
            <Text style={homeStyles.retryButtonText}>Повторить</Text>
          </TouchableOpacity>
        </View>
      ) : filteredAddresses.length === 0 ? (
        <Text style={homeStyles.emptyText}>Свободных кладовок пока нет.</Text>
      ) : (
        <FlatList
          data={filteredAddresses}
          keyExtractor={item => item.addressId}
          contentContainerStyle={homeStyles.listContent}
          showsVerticalScrollIndicator={false}
          renderItem={({item}) => {
            const formattedAddress = [
              item.street,
              item.building,
              item.structure ? `стр. ${item.structure}` : '',
            ]
              .filter(Boolean)
              .join(', ');

            return (
              <AddressCardItem
                item={item}
                onPress={() => {
                  navigation.navigate('StorageScheme', {
                    address: formattedAddress || item.street || 'Склад',
                    addressId: item.addressId,
                  });
                }}
              />
            );
          }}
        />
      )}

      <BottomNav activeTab="Home" />
    </View>
  );
}
