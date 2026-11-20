import React from 'react';
import {View, Text, TouchableOpacity, ScrollView} from 'react-native';
import {homeStyles} from '../styles/homeStyles';

export interface AddressCardData {
  addressId: string;
  city: string;
  street: string;
  building?: string;  // дом / корпус / блок
  block?: string;     // если с бэкенда приходит block
  structure?: string; // строение
  stroenie?: string;  // если с бэкенда приходит stroenie
  totalUnits: number;
  freeUnits: number;
  sizes: {
    area: number;
    count: number;
  }[];
}

interface AddressCardProps {
  item: AddressCardData;
  onPress?: () => void;
}

// Форматирование полного адреса
function formatAddress(item: AddressCardData): string {
  const parts: string[] = [];

  if (item.street) {
    parts.push(item.street);
  }

  // Номер дома / блока
  const houseNum = item.building || item.block;
  if (houseNum) {
    const hasPrefix = houseNum.toLowerCase().includes('д') || houseNum.toLowerCase().includes('дом');
    parts.push(hasPrefix ? houseNum : `д. ${houseNum}`);
  }

  // Строение
  const structNum = item.structure || item.stroenie;
  if (structNum) {
    const hasPrefix = structNum.toLowerCase().includes('стр');
    parts.push(hasPrefix ? structNum : `стр. ${structNum}`);
  }

  return parts.length > 0 ? parts.join(', ') : 'Адрес не указан';
}

export default function AddressCardItem({item, onPress}: AddressCardProps) {
  return (
    <View style={homeStyles.card}>
      {/* Область фото (заглушка) */}
      <View style={homeStyles.cardImageHeader}>
        <View style={homeStyles.cardImagePlaceholder}>
          <Text style={homeStyles.cardImageEmoji}>🏭</Text>
        </View>

        <View style={homeStyles.availabilityBadge}>
          <Text style={homeStyles.availabilityText}>
            Свободно: {item.freeUnits} из {item.totalUnits}
          </Text>
        </View>
      </View>

      <View style={homeStyles.cardBody}>
        {/* Город и Цена */}
        <View style={homeStyles.titlePriceRow}>
          <Text style={homeStyles.cityTitle}>{item.city}</Text>
          <Text style={homeStyles.priceText}>от 3 240 ₽</Text>
        </View>

        {/* адрес */}
        <View style={homeStyles.addressRow}>
          <Text style={homeStyles.addressText}>
            📍 {formatAddress(item)}
          </Text>
        </View>

        {/* Габариты боксов */}
        <Text style={homeStyles.sizeLabel}>Размер кладовки</Text>

        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          style={homeStyles.badgesScroll}>
          {item.sizes.map(size => (
            <View key={size.area} style={homeStyles.sizeBadge}>
              <Text style={homeStyles.sizeBadgeArea}>{size.area} м²</Text>
              <Text style={homeStyles.sizeBadgeUnits}>{size.count} бокса</Text>
            </View>
          ))}
        </ScrollView>

        <View style={homeStyles.cardFooter}>
          <TouchableOpacity style={homeStyles.actionButton} onPress={onPress}>
            <Text style={homeStyles.actionButtonText}>Выбрать</Text>
          </TouchableOpacity>
        </View>
      </View>
    </View>
  );
}