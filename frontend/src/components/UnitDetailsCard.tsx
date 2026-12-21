import React from 'react';
import {Text, TouchableOpacity, View} from 'react-native';

import HomeScreenGeoIcon from '../assets/icons/homeScreenGeo.svg';
import {schemeStyles} from '../styles';
import {StorageUnit} from './StorageUnitBox';

interface UnitDetailsCardProps {
  unit: StorageUnit;
  address: string;
  onBook: (unit: StorageUnit) => void;
}

export const UnitDetailsCard: React.FC<UnitDetailsCardProps> = ({unit, address, onBook}) => {
  return (
    <View style={schemeStyles.selectedCard}>
      {/* Верхний блок: Площадь в квадрате, Код бокса, Бейдж, Адрес и Цена */}
      <View style={schemeStyles.cardTopRow}>
        <View style={schemeStyles.cardLeftGroup}>
          <View style={schemeStyles.cardAreaSquare}>
            <Text style={schemeStyles.cardAreaSquareText}>{unit.area} м²</Text>
          </View>

          <View style={schemeStyles.cardTitleColumn}>
            <View style={schemeStyles.cardCodeRow}>
              <Text style={schemeStyles.cardCodeText}>{unit.code}</Text>
              {unit.isPromo && (
                <View style={schemeStyles.cardPromoTag}>
                  <Text style={schemeStyles.cardPromoTagText}>Акция</Text>
                </View>
              )}
            </View>

            <View style={schemeStyles.cardAddressRow}>
              <View
                style={{
                  width: 12,
                  height: 14,
                  marginRight: 4,
                  justifyContent: 'center',
                  alignItems: 'center',
                }}>
                <HomeScreenGeoIcon width={12} height={14} />
              </View>
              <Text style={schemeStyles.cardAddressText} numberOfLines={1}>
                {address}
              </Text>
            </View>
          </View>
        </View>

        <View style={schemeStyles.cardPriceColumn}>
          <Text style={schemeStyles.cardPriceValue}>{unit.price.toLocaleString('ru-RU')} ₽</Text>
          <Text style={schemeStyles.cardPricePeriod}>за месяц</Text>
        </View>
      </View>

      {/* Кнопка бронирования */}
      <TouchableOpacity
        style={schemeStyles.bookButton}
        activeOpacity={0.85}
        onPress={() => onBook(unit)}>
        <Text style={schemeStyles.bookButtonText}>Забронировать этот бокс</Text>
      </TouchableOpacity>

      {/* Информационная плашка безопасности */}
      <View style={schemeStyles.securityBanner}>
        <Text style={schemeStyles.securityIconText}>🛡️</Text>
        <Text style={schemeStyles.securityText}>
          Круглосуточный доступ 24/7, индивидуальный электронный ключ, охрана и видеонаблюдение.
        </Text>
      </View>
    </View>
  );
};
