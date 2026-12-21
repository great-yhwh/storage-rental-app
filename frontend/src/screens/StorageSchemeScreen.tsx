import React, {useCallback, useEffect, useMemo, useState} from 'react';
import {SafeAreaView, ScrollView, Text, TouchableOpacity, View} from 'react-native';

import type {NativeStackScreenProps} from '@react-navigation/native-stack';

import {ChevronIcon, FilterIcon, HomeScreenGeoIcon} from '../assets/icons';
import BottomNav from '../components/BottomNav';
import {StorageFloorPlan} from '../components/StorageFloorPlan';
import {StorageSchemeSkeleton} from '../components/StorageSchemeSkeleton';
import {StorageUnit} from '../components/StorageUnitBox';
import {UnitDetailsCard} from '../components/UnitDetailsCard';
import type {RootStackParamList} from '../navigation/AppNavigator';
import {StorageUnit as ApiStorageUnit, getAvailableUnits} from '../services/api';
import {wsService} from '../services/websocket';
import {schemeStyles} from '../styles';
import StorageFilterModal, {FilterValues} from './StorageFilterModal';

type Props = NativeStackScreenProps<RootStackParamList, 'StorageScheme'>;

export default function StorageSchemeScreen({navigation, route}: Props) {
  const warehouseAddress = route?.params?.address || 'Склад';
  const targetAddressId = route?.params?.addressId;

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [units, setUnits] = useState<StorageUnit[]>([]);
  const [selectedUnit, setSelectedUnit] = useState<StorageUnit | null>(null);

  // Фильтры
  const [isFilterModalOpen, setIsFilterModalOpen] = useState(false);
  const [filters, setFilters] = useState<FilterValues>({
    area: null,
    onlyPromo: false,
  });

  // Загрузка и маппинг кладовок с бэкенда
  const loadUnits = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const rawUnits: ApiStorageUnit[] = await getAvailableUnits();

      const filteredByAddress = targetAddressId
        ? rawUnits.filter((u: any) => String(u.address?.id) === String(targetAddressId))
        : rawUnits;

      const mappedUnits: StorageUnit[] = filteredByAddress.map((u: any, idx: number) => {
        const code =
          u.code ||
          u.number ||
          (idx % 2 === 0 ? `A-${101 + Math.floor(idx / 2)}` : `B-${201 + Math.floor(idx / 2)}`);

        let row: 'A' | 'B';
        const upperCode = code.toUpperCase();
        if (u.row === 'B' || u.row === 'b' || upperCode.startsWith('B')) {
          row = 'B';
        } else if (u.row === 'A' || u.row === 'a' || upperCode.startsWith('A')) {
          row = 'A';
        } else {
          row = idx % 2 === 1 ? 'B' : 'A';
        }

        const isOccupied =
          u.isPublished === false ||
          u.status === 'OCCUPIED' ||
          u.status === 'BOOKED' ||
          u.status === 'occupied';

        return {
          id: String(u.id),
          code,
          number: u.number || code,
          row,
          area: Number(u.area) || 0,
          price: Number(u.price || u.pricePerMonth || Math.round(Number(u.area) * 1100)),
          status: isOccupied ? 'occupied' : 'free',
          isPromo: Boolean(u.isPromo),
          media: u.media || [], // ← Сохраняем фотографии бокса
          address: u.address, // ← Сохраняем адрес и его медиа
        };
      });

      setUnits(mappedUnits);

      const firstFree = mappedUnits.find(u => u.status === 'free') || mappedUnits[0] || null;
      setSelectedUnit(prev => {
        if (!prev) {
          return firstFree;
        }
        const exists = mappedUnits.find(u => u.id === prev.id);
        return exists || firstFree;
      });
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Не удалось загрузить схему склада';
      setError(msg);
    } finally {
      setLoading(false);
    }
  }, [targetAddressId]);

  useEffect(() => {
    loadUnits();

    const unsubscribe = wsService.onMessage(data => {
      if (data?.type === 'STORAGE_UPDATE') {
        loadUnits();
      }
    });

    return () => {
      unsubscribe();
    };
  }, [loadUnits]);

  const availableAreas = useMemo(() => {
    const areaSet = new Set<number>();
    units.forEach(u => {
      if (u.area > 0) {
        areaSet.add(u.area);
      }
    });
    return Array.from(areaSet).sort((a, b) => a - b);
  }, [units]);

  const promoAreas = useMemo(() => {
    const pSet = new Set<number>();
    units.forEach(u => {
      if (u.isPromo && u.area > 0) {
        pSet.add(u.area);
      }
    });
    return Array.from(pSet);
  }, [units]);

  const activeFilterCount = (filters.area !== null ? 1 : 0) + (filters.onlyPromo ? 1 : 0);
  const isFilterActive = activeFilterCount > 0;

  const rowAUnits = useMemo(() => units.filter(u => u.row === 'A'), [units]);
  const rowBUnits = useMemo(() => units.filter(u => u.row === 'B'), [units]);

  const checkUnitMatchesFilter = (unit: StorageUnit) => {
    if (!isFilterActive) {
      return true;
    }
    if (filters.area !== null && unit.area !== filters.area) {
      return false;
    }
    return !(filters.onlyPromo && !unit.isPromo);
  };

  const handleUnitPress = (unit: StorageUnit) => {
    setSelectedUnit(unit);
  };

  const handleBook = (unit: StorageUnit) => {
    navigation.navigate('Booking', {
      unit,
      address: warehouseAddress,
      addressId: targetAddressId,
    });
  };

  return (
    <SafeAreaView style={schemeStyles.safeArea}>
      <View style={schemeStyles.container}>
        <ScrollView contentContainerStyle={schemeStyles.scrollContent} bounces={false}>
          {/* Хедер и строка адреса всегда видны сразу */}
          <View style={schemeStyles.header}>
            <View style={schemeStyles.titleRow}>
              <TouchableOpacity
                style={schemeStyles.backButton}
                onPress={() => navigation.goBack()}
                activeOpacity={0.7}>
                <ChevronIcon width={22} height={22} style={{transform: [{rotate: '180deg'}]}} />
              </TouchableOpacity>
              <Text style={schemeStyles.headerTitle}>Аренда кладовки</Text>
            </View>

            {/* Строка адреса и кнопка фильтра */}
            <View style={schemeStyles.searchRow}>
              <View style={schemeStyles.addressInputContainer}>
                <HomeScreenGeoIcon width={18} height={18} />
                <Text style={schemeStyles.addressText} numberOfLines={1}>
                  {warehouseAddress}
                </Text>
              </View>

              <TouchableOpacity
                style={[
                  schemeStyles.filterButton,
                  isFilterActive && schemeStyles.filterButtonActive,
                ]}
                activeOpacity={0.8}
                onPress={() => setIsFilterModalOpen(true)}>
                <FilterIcon width={20} height={20} />
                <View
                  style={[
                    schemeStyles.filterBadge,
                    isFilterActive && schemeStyles.filterBadgeActive,
                  ]}>
                  <Text
                    style={[
                      schemeStyles.filterBadgeText,
                      isFilterActive && schemeStyles.filterBadgeTextActive,
                    ]}>
                    {activeFilterCount}
                  </Text>
                </View>
              </TouchableOpacity>
            </View>
          </View>

          {/* Чипсы активных фильтров */}
          {isFilterActive && (
            <ScrollView
              horizontal
              showsHorizontalScrollIndicator={false}
              style={schemeStyles.filterChipsScroll}
              contentContainerStyle={schemeStyles.filterChipsContainer}>
              {filters.area !== null && (
                <TouchableOpacity
                  style={schemeStyles.chipArea}
                  onPress={() => setFilters({...filters, area: null})}>
                  <Text style={schemeStyles.chipAreaText}>{filters.area} м²</Text>
                  <Text style={schemeStyles.chipCloseIcon}>✕</Text>
                </TouchableOpacity>
              )}

              {filters.onlyPromo && (
                <TouchableOpacity
                  style={schemeStyles.chipPromo}
                  onPress={() => setFilters({...filters, onlyPromo: false})}>
                  <Text style={schemeStyles.chipPromoText}>Только с акцией</Text>
                  <Text style={schemeStyles.chipCloseIconWhite}>✕</Text>
                </TouchableOpacity>
              )}
            </ScrollView>
          )}

          {/* Контент схемы: Скелетон / Ошибка / Пусто / Интерактивная схема */}
          {loading ? (
            <StorageSchemeSkeleton />
          ) : error ? (
            <View style={schemeStyles.errorContainer}>
              <Text style={schemeStyles.errorText}>{error}</Text>
              <TouchableOpacity onPress={loadUnits} style={schemeStyles.retryButton}>
                <Text style={schemeStyles.retryButtonText}>Повторить</Text>
              </TouchableOpacity>
            </View>
          ) : units.length === 0 ? (
            <View style={schemeStyles.stateContainer}>
              <Text style={schemeStyles.emptyText}>На этом складе пока нет боксов</Text>
            </View>
          ) : (
            <View style={schemeStyles.schemeContainer}>
              {/* Вынесенный компонент схемы */}
              <StorageFloorPlan
                rowAUnits={rowAUnits}
                rowBUnits={rowBUnits}
                selectedUnit={selectedUnit}
                checkUnitMatchesFilter={checkUnitMatchesFilter}
                onUnitPress={handleUnitPress}
              />

              {/* Карточка выбранного бокса */}
              {selectedUnit && (
                <UnitDetailsCard
                  unit={selectedUnit}
                  address={warehouseAddress}
                  onBook={handleBook}
                />
              )}
            </View>
          )}
        </ScrollView>

        <BottomNav activeTab="Home" />

        <StorageFilterModal
          visible={isFilterModalOpen}
          initialFilters={filters}
          availableAreas={availableAreas}
          promoAreas={promoAreas}
          onClose={() => setIsFilterModalOpen(false)}
          onApply={newFilters => {
            setFilters(newFilters);
            setIsFilterModalOpen(false);
          }}
        />
      </View>
    </SafeAreaView>
  );
}

export {StorageSchemeScreen};
