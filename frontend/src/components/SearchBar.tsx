import React from 'react';
import {TextInput, View} from 'react-native';

import HomeScreenSearchIcon from '../assets/icons/homeScreenSearch.svg';
import {colors, homeStyles} from '../styles';

interface SearchBarProps {
  value: string;
  onChangeText: (text: string) => void;
}

export default function SearchBar({value, onChangeText}: SearchBarProps) {
  return (
    <View style={homeStyles.searchBar}>
      <View
        style={{
          width: 20,
          height: 20,
          marginRight: 10,
          justifyContent: 'center',
          alignItems: 'center',
        }}>
        <HomeScreenSearchIcon width={20} height={20} />
      </View>
      <TextInput
        style={homeStyles.searchInput}
        placeholder="Поиск по адресу или названию"
        placeholderTextColor={colors.placeholder}
        value={value}
        onChangeText={onChangeText}
      />
    </View>
  );
}
