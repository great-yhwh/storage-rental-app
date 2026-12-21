import React from 'react';
import {View} from 'react-native';

import {profileStyles} from '../styles';
import {Skeleton} from './Skeleton';

export const ProfileStorageCardSkeleton: React.FC = () => {
  return (
    <View style={profileStyles.rentCard}>
      {/* Левая часть: иконка + 2 строчки адреса */}
      <View style={profileStyles.rentCardLeft}>
        <Skeleton width={44} height={44} borderRadius={12} />
        <View style={[profileStyles.rentDetails, {marginLeft: 12}]}>
          <Skeleton width={130} height={15} borderRadius={4} style={{marginBottom: 6}} />
          <Skeleton width={75} height={12} borderRadius={4} />
        </View>
      </View>

      {/* Правая часть: бейдж статуса + стрелочка */}
      <View style={profileStyles.rentRight}>
        <Skeleton width={88} height={24} borderRadius={12} style={{marginRight: 8}} />
        <Skeleton width={12} height={14} borderRadius={4} />
      </View>
    </View>
  );
};
