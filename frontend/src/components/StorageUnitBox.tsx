import React from 'react';
import {StyleSheet, Text, TouchableOpacity, View} from 'react-native';

import {LockIcon} from '../assets/icons';
import type {MediaItem} from '../services/api';
import {schemeStyles} from '../styles';

export interface StorageUnit {
  id: string;
  code: string;
  row: 'A' | 'B';
  area: number;
  price: number;
  status: 'free' | 'occupied';
  isPromo?: boolean;
  // Поля для вывода фотографий и адреса:
  media?: MediaItem[];
  address?: any;
  number?: string;
}

interface StorageUnitBoxProps {
  unit: StorageUnit;
  isSelected: boolean;
  isDimmed: boolean;
  onPress: (unit: StorageUnit) => void;
}

export const StorageUnitBox: React.FC<StorageUnitBoxProps> = ({
  unit,
  isSelected,
  isDimmed,
  onPress,
}) => {
  const isOccupied = unit.status === 'occupied';

  const handlePress = () => {
    if (isOccupied || isDimmed) {
      return;
    }
    onPress(unit);
  };

  return (
    <TouchableOpacity
      style={[
        schemeStyles.unitBox,
        isSelected && schemeStyles.unitBoxSelected,
        !isSelected && isOccupied && schemeStyles.unitBoxOccupied,
        !isSelected && !isOccupied && isDimmed && schemeStyles.unitBoxDimmed,
      ]}
      activeOpacity={isOccupied || isDimmed ? 1 : 0.7}
      onPress={handlePress}>
      {/* Бейдж акции */}
      {unit.isPromo && !isOccupied && (
        <View style={schemeStyles.unitPromoBadge}>
          <Text style={schemeStyles.unitPromoBadgeText}>%</Text>
        </View>
      )}

      {/* Верхняя строка: Код бокса, бейдж фото и статус (замок) */}
      <View style={schemeStyles.unitHeaderRow}>
        <View style={boxStyles.codeContainer}>
          <Text
            style={[
              schemeStyles.unitCodeText,
              isOccupied && schemeStyles.unitCodeOccupied,
              isDimmed && schemeStyles.unitCodeDimmed,
            ]}>
            {unit.code}
          </Text>
        </View>

        {isOccupied && <LockIcon width={14} height={14} />}
      </View>

      {/* Нижняя строка: Площадь и Цена */}
      <View style={schemeStyles.unitFooterRow}>
        <Text style={schemeStyles.unitAreaText}>{unit.area} м²</Text>
        <Text
          style={[
            schemeStyles.unitPriceText,
            isOccupied && schemeStyles.unitPriceOccupied,
            isSelected && schemeStyles.unitPriceSelected,
            isDimmed && schemeStyles.unitPriceDimmed,
          ]}>
          {unit.price.toLocaleString('ru-RU')} ₽
        </Text>
      </View>
    </TouchableOpacity>
  );
};

const boxStyles = StyleSheet.create({
  codeContainer: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  photoIndicator: {
    marginLeft: 4,
    opacity: 0.85,
  },
  photoIndicatorIcon: {
    fontSize: 10,
  },
});
