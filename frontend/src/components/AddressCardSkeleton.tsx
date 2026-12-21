import React from 'react';
import {StyleSheet, View} from 'react-native';

import {homeStyles} from '../styles';
import {Skeleton} from './Skeleton';

export const AddressCardSkeleton: React.FC = () => {
  return (
    <View style={homeStyles.card}>
      {/* 1. Блок фото здания с бейджем доступности */}
      <View style={[homeStyles.cardImageHeader, skeletonStyles.imageHeader]}>
        <Skeleton width="100%" height="100%" borderRadius={0} />

        {/* Бейдж "Свободно: X из Y" */}
        <View style={skeletonStyles.availabilityBadgeSkeleton}>
          <Skeleton width={120} height={22} borderRadius={12} />
        </View>
      </View>

      {/* 2. Тело карточки */}
      <View style={homeStyles.cardBody}>
        {/* Город и Цена */}
        <View style={[homeStyles.titlePriceRow, {marginBottom: 10}]}>
          <Skeleton width="48%" height={20} borderRadius={6} />
          <View style={{alignItems: 'flex-end'}}>
            <Skeleton width={85} height={18} borderRadius={4} style={{marginBottom: 4}} />
            <Skeleton width={50} height={12} borderRadius={4} />
          </View>
        </View>

        {/* Адрес с геометкой */}
        <View style={skeletonStyles.addressRow}>
          <Skeleton width={14} height={14} borderRadius={7} style={{marginRight: 8}} />
          <Skeleton width="65%" height={14} borderRadius={4} />
        </View>

        {/* Заголовок "РАЗМЕР КЛАДОВКИ" */}
        <Skeleton width={110} height={11} borderRadius={4} style={{marginBottom: 10}} />

        {/* Бейджи размеров боксов */}
        <View style={skeletonStyles.badgesRow}>
          <Skeleton width={74} height={48} borderRadius={8} style={{marginRight: 8}} />
          <Skeleton width={74} height={48} borderRadius={8} style={{marginRight: 8}} />
          <Skeleton width={74} height={48} borderRadius={8} />
        </View>

        {/* Разделитель и кнопка "Выбрать" */}
        <View style={homeStyles.cardFooter}>
          <Skeleton width="100%" height={44} borderRadius={12} />
        </View>
      </View>
    </View>
  );
};

const skeletonStyles = StyleSheet.create({
  imageHeader: {
    backgroundColor: '#ECE8DF',
    overflow: 'hidden',
    position: 'relative',
  },
  availabilityBadgeSkeleton: {
    position: 'absolute',
    top: 12,
    right: 12,
  },
  addressRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 14,
  },
  badgesRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 14,
  },
});
