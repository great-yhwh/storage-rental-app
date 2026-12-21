import React from 'react';
import {StyleSheet, View} from 'react-native';

import {Skeleton} from './Skeleton';

export const BookingCardSkeleton: React.FC = () => {
  return (
    <View style={skeletonStyles.card}>
      {/* 1. Блок фото кладовки (сверху) */}
      <View style={skeletonStyles.imagePlaceholder}>
        <Skeleton width="100%" height="100%" borderRadius={0} />
        {/* Бейдж статуса */}
        <View style={skeletonStyles.statusBadgeSkeleton}>
          <Skeleton width={110} height={18} borderRadius={10} />
        </View>
      </View>

      {/* 2. Тело карточки */}
      <View style={skeletonStyles.cardBody}>
        {/* Адрес и цена */}
        <View style={skeletonStyles.headerRow}>
          <View style={{flex: 1, marginRight: 16}}>
            <Skeleton width="85%" height={16} borderRadius={4} style={{marginBottom: 8}} />
            <Skeleton width="55%" height={13} borderRadius={4} />
          </View>

          <View style={{alignItems: 'flex-end'}}>
            <Skeleton width={75} height={18} borderRadius={4} style={{marginBottom: 4}} />
            <Skeleton width={45} height={12} borderRadius={4} />
          </View>
        </View>

        {/* Срок аренды */}
        <View style={skeletonStyles.validityRow}>
          <Skeleton width={120} height={13} borderRadius={4} />
          <Skeleton width={90} height={13} borderRadius={4} />
        </View>

        {/* Кнопка "Оплатить" */}
        <Skeleton width="100%" height={40} borderRadius={10} />
      </View>
    </View>
  );
};

const skeletonStyles = StyleSheet.create({
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    marginBottom: 16,
    overflow: 'hidden',
    borderWidth: 1,
    borderColor: '#ECE8DF',
  },
  imagePlaceholder: {
    width: '100%',
    height: 120,
    position: 'relative',
  },
  statusBadgeSkeleton: {
    position: 'absolute',
    top: 10,
    left: 10,
  },
  cardBody: {
    padding: 16,
  },
  headerRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    marginBottom: 14,
  },
  validityRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 16,
    paddingTop: 8,
    borderTopWidth: 1,
    borderTopColor: '#F5F2EB',
  },
});
