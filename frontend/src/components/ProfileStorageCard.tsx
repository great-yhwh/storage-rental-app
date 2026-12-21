import React from 'react';
import {Text, TouchableOpacity, View} from 'react-native';

import {ChevronIcon, StorageIcon} from '../assets/icons';
import {MyRequest} from '../services/api';
import {profileStyles} from '../styles';

const WARNING_STATUSES = new Set(['EXPIRING', 'EXPIRED', 'REJECTED', 'CANCELLED']);

function formatAddress(req: MyRequest): string {
  const parts = [
    req.addressCity,
    req.addressStreet,
    req.addressBlock,
    req.addressStroenie ? `стр. ${req.addressStroenie}` : null,
  ].filter(Boolean);
  return parts.join(', ') || 'Адрес не указан';
}

interface ProfileStorageCardProps {
  item: MyRequest;
  onPress?: () => void;
}

export const ProfileStorageCard: React.FC<ProfileStorageCardProps> = ({item, onPress}) => {
  const isWarning = item.statusCode ? WARNING_STATUSES.has(item.statusCode) : false;

  return (
    <TouchableOpacity
      activeOpacity={0.8}
      onPress={onPress}
      disabled={!onPress}
      style={profileStyles.rentCard}>
      {/* Левая часть: иконка и адрес с характеристиками */}
      <View style={profileStyles.rentCardLeft}>
        <View style={profileStyles.rentIconBox}>
          <StorageIcon width={24} height={24} />
        </View>
        <View style={profileStyles.rentDetails}>
          <Text style={profileStyles.rentTitle} numberOfLines={1}>
            {formatAddress(item)}
          </Text>
          <Text style={profileStyles.rentSub}>
            {item.unitNumber ?? '—'} {item.unitArea ?? 0} м²
          </Text>
        </View>
      </View>

      {/* Правая часть: бейдж статуса и шеврон */}
      <View style={profileStyles.rentRight}>
        <View
          style={isWarning ? profileStyles.statusBadgeExpiring : profileStyles.statusBadgeActive}>
          <Text
            style={isWarning ? profileStyles.statusTextExpiring : profileStyles.statusTextActive}>
            {item.statusName ?? 'В обработке'}
          </Text>
        </View>
        <ChevronIcon width={16} height={16} />
      </View>
    </TouchableOpacity>
  );
};
