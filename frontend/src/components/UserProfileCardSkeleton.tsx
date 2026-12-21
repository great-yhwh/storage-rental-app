import React from 'react';
import {View} from 'react-native';

import {profileStyles} from '../styles';
import {Skeleton} from './Skeleton';

export const UserProfileCardSkeleton: React.FC = () => {
  return (
    <View style={profileStyles.userCard}>
      {/* Верхний ряд: Аватарка + Имя/Телефон */}
      <View style={profileStyles.userInfoRow}>
        {/* Круглый скелетон аватарки */}
        <Skeleton width={52} height={52} borderRadius={26} />

        {/* Текстовые поля */}
        <View style={[profileStyles.userDetails, {marginLeft: 12}]}>
          <Skeleton width={150} height={18} borderRadius={4} style={{marginBottom: 8}} />
          <Skeleton width={110} height={14} borderRadius={4} />
        </View>
      </View>

      {/* Нижняя кнопка перехода */}
      <View style={{marginTop: 14}}>
        <Skeleton width="100%" height={46} borderRadius={12} />
      </View>
    </View>
  );
};
