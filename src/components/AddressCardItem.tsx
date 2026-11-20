import React from 'react';
import {View, Text, TouchableOpacity, ScrollView} from 'react-native';
import {homeStyles} from '../styles/homeStyles';

export interface AddressCardData {
  addressId: string;
  city: string;
  street: string;
  building: string;
  structure: string;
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

export default function AddressCardItem({item, onPress}: AddressCardProps) {
  return (
    <View style={homeStyles.card}>
      {/* Область фото заглушка с эмодзи */}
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
        <View style={homeStyles.titlePriceRow}>
          <Text style={homeStyles.cityTitle}>{item.city}</Text>
          <Text style={homeStyles.priceText}>от 3 240 ₽</Text>
        </View>

        <View style={homeStyles.addressRow}>
          <Text style={homeStyles.addressText}>
            📍 {item.street}, {item.building}
            {item.structure ? `, стр. ${item.structure}` : ''}
          </Text>
        </View>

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
