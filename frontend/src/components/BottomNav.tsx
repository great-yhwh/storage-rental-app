import React from 'react';
import {Text, TouchableOpacity, View} from 'react-native';

import {useNavigation} from '@react-navigation/native';
import type {NativeStackNavigationProp} from '@react-navigation/native-stack';

import {NavButtonBookingsIcon, NavButtonProfileIcon, NavButtonSearchIcon} from '../assets/icons';
import type {RootStackParamList} from '../navigation/AppNavigator';
import {colors, homeStyles} from '../styles';

export type TabType = 'Home' | 'Bookings' | 'Profile';

interface BottomNavProps {
  activeTab: TabType;
}

export default function BottomNav({activeTab}: BottomNavProps) {
  const navigation = useNavigation<NativeStackNavigationProp<RootStackParamList>>();

  return (
    <View style={homeStyles.bottomNav}>
      {/* Поиск */}
      <TouchableOpacity
        style={[homeStyles.navButton, activeTab === 'Home' && homeStyles.navButtonActive]}
        activeOpacity={0.8}
        onPress={() => {
          if (activeTab !== 'Home') {
            navigation.navigate('Home');
          }
        }}>
        <NavButtonSearchIcon
          width={20}
          height={20}
          color={activeTab === 'Home' ? colors.textNavActive : colors.textNavInactive}
        />
        <Text style={activeTab === 'Home' ? homeStyles.navTextActive : homeStyles.navText}>
          Поиск
        </Text>
      </TouchableOpacity>

      {/* Брони */}
      <TouchableOpacity
        style={[homeStyles.navButton, activeTab === 'Bookings' && homeStyles.navButtonActive]}
        activeOpacity={0.8}
        onPress={() => {
          if (activeTab !== 'Bookings') {
            navigation.navigate('Bookings');
          }
        }}>
        <NavButtonBookingsIcon
          width={20}
          height={20}
          color={activeTab === 'Bookings' ? colors.textNavActive : colors.textNavInactive}
        />
        <Text style={activeTab === 'Bookings' ? homeStyles.navTextActive : homeStyles.navText}>
          Брони
        </Text>
      </TouchableOpacity>

      {/* Профиль */}
      <TouchableOpacity
        style={[homeStyles.navButton, activeTab === 'Profile' && homeStyles.navButtonActive]}
        activeOpacity={0.8}
        onPress={() => {
          if (activeTab !== 'Profile') {
            navigation.navigate('Profile');
          }
        }}>
        <NavButtonProfileIcon
          width={20}
          height={20}
          color={activeTab === 'Profile' ? colors.textNavActive : colors.textNavInactive}
        />
        <Text style={activeTab === 'Profile' ? homeStyles.navTextActive : homeStyles.navText}>
          Профиль
        </Text>
      </TouchableOpacity>
    </View>
  );
}
