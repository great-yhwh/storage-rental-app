import React from 'react';
import {View, Text, TouchableOpacity} from 'react-native';
import {useNavigation} from '@react-navigation/native';
import type {NativeStackNavigationProp} from '@react-navigation/native-stack';
import type {RootStackParamList} from '../navigation/AppNavigator';
import {homeStyles} from '../styles/homeStyles';

export type TabType = 'Home' | 'Bookings' | 'Profile';

interface BottomNavProps {
  activeTab: TabType;
}

export default function BottomNav({activeTab}: BottomNavProps) {
  const navigation =
    useNavigation<NativeStackNavigationProp<RootStackParamList>>();

  return (
    <View style={homeStyles.bottomNav}>
      {/* Поиск */}
      <TouchableOpacity
        style={[
          homeStyles.navButton,
          activeTab === 'Home' && homeStyles.navButtonActive,
        ]}
        onPress={() => {
          if (activeTab !== 'Home') {
            navigation.navigate('Home');
          }
        }}>
        <Text>🔎</Text>
        <Text
          style={
            activeTab === 'Home' ? homeStyles.navTextActive : homeStyles.navText
          }>
          Поиск
        </Text>
      </TouchableOpacity>

      {/* Брони */}
      <TouchableOpacity
        style={[
          homeStyles.navButton,
          activeTab === 'Bookings' && homeStyles.navButtonActive,
        ]}>
        <Text>📑</Text>
        <Text
          style={
            activeTab === 'Bookings'
              ? homeStyles.navTextActive
              : homeStyles.navText
          }>
          Брони
        </Text>
      </TouchableOpacity>

      {/* Профиль */}
      <TouchableOpacity
        style={[
          homeStyles.navButton,
          activeTab === 'Profile' && homeStyles.navButtonActive,
        ]}
        onPress={() => {
          if (activeTab !== 'Profile') {
            navigation.navigate('Profile');
          }
        }}>
        <Text>👤</Text>
        <Text
          style={
            activeTab === 'Profile'
              ? homeStyles.navTextActive
              : homeStyles.navText
          }>
          Профиль
        </Text>
      </TouchableOpacity>
    </View>
  );
}
