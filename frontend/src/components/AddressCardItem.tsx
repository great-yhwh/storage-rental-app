import React from 'react';
import {Image, ScrollView, StyleSheet, Text, TouchableOpacity, View} from 'react-native';

import HomeScreenGeoIcon from '../assets/icons/homeScreenGeo.svg';
import {getFullImageUrl} from '../services/api';
import {homeStyles} from '../styles';

// путь к утилите

export interface AddressCardData {
  addressId: string;
  city: string;
  street: string;
  building?: string;
  block?: string;
  structure?: string;
  stroenie?: string;
  totalUnits: number;
  freeUnits: number;
  // Поля медиа из бэкенда:
  imageUrl?: string;
  media?: Array<{id?: number; fileUrl: string}>;
  sizes: {
    area: number;
    count: number;
  }[];
}

interface AddressCardProps {
  item: AddressCardData;
  onPress?: () => void;
}

function formatAddress(item: AddressCardData): string {
  const parts: string[] = [];

  if (item.street) {
    parts.push(item.street);
  }

  const houseNum = item.building || item.block;
  if (houseNum) {
    const hasPrefix =
      houseNum.toLowerCase().includes('д') || houseNum.toLowerCase().includes('дом');
    parts.push(hasPrefix ? houseNum : `д. ${houseNum}`);
  }

  const structNum = item.structure || item.stroenie;
  if (structNum) {
    const hasPrefix = structNum.toLowerCase().includes('стр');
    parts.push(hasPrefix ? structNum : `стр. ${structNum}`);
  }

  return parts.length > 0 ? parts.join(', ') : 'Адрес не указан';
}

export default function AddressCardItem({item, onPress}: AddressCardProps) {
  // Получаем первое фото здания/комплекса
  const rawImage = item.imageUrl || item.media?.[0]?.fileUrl;
  const addressImageUri = getFullImageUrl(rawImage);

  return (
    <View style={homeStyles.card}>
      {/* Область фото */}
      <View style={homeStyles.cardImageHeader}>
        {addressImageUri ? (
          <Image
            source={{uri: addressImageUri}}
            style={StyleSheet.absoluteFillObject}
            resizeMode="cover"
          />
        ) : (
          <View style={homeStyles.cardImagePlaceholder}>
            <Text style={homeStyles.cardImageEmoji}>🏭</Text>
          </View>
        )}

        <View style={homeStyles.availabilityBadge}>
          <Text style={homeStyles.availabilityText}>
            Свободно: {item.freeUnits} из {item.totalUnits}
          </Text>
        </View>
      </View>

      <View style={homeStyles.cardBody}>
        {/* Город и Цена */}
        <View style={homeStyles.titlePriceRow}>
          <Text style={homeStyles.cityTitle} numberOfLines={1}>
            {item.street || item.city || 'Склад'}
          </Text>
          <View style={homeStyles.priceBlock}>
            <Text style={homeStyles.priceText}>от 3 240 ₽</Text>
            <Text style={homeStyles.priceSubText}>в месяц</Text>
          </View>
        </View>

        {/* Адрес с SVG-геометкой */}
        <View style={homeStyles.addressRow}>
          <View
            style={{
              width: 12,
              height: 14,
              marginRight: 6,
              justifyContent: 'center',
              alignItems: 'center',
            }}>
            <HomeScreenGeoIcon width={12} height={14} />
          </View>
          <Text style={homeStyles.addressText}>{formatAddress(item)}</Text>
        </View>

        {/* Габариты боксов */}
        <Text style={homeStyles.sizeLabel}>РАЗМЕР КЛАДОВКИ</Text>

        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={homeStyles.badgesScroll}>
          {item.sizes.map(size => (
            <View key={size.area} style={homeStyles.sizeBadge}>
              <Text style={homeStyles.sizeBadgeArea}>{size.area} м²</Text>
              <Text style={homeStyles.sizeBadgeUnits}>{size.count} бокса</Text>
            </View>
          ))}
        </ScrollView>

        {/* Разделитель и кнопка */}
        <View style={homeStyles.cardFooter}>
          <TouchableOpacity style={homeStyles.actionButton} activeOpacity={0.85} onPress={onPress}>
            <Text style={homeStyles.actionButtonText}>Выбрать</Text>
          </TouchableOpacity>
        </View>
      </View>
    </View>
  );
}
