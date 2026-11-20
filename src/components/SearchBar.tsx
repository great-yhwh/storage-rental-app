import React from 'react';
import {View, Text, TextInput} from 'react-native';
import {homeStyles} from '../styles/homeStyles';

interface SearchBarProps {
  value: string;
  onChangeText: (text: string) => void;
}

export default function SearchBar({onChangeText}: SearchBarProps) {
  return (
    <View style={homeStyles.searchBar}>
      {/* eslint-disable-next-line react-native/no-inline-styles */}
      <Text style={{fontSize: 16}}>🔍</Text>
      <TextInput
        style={homeStyles.searchInput}
        placeholder="Поиск по адресу или названию"
        placeholderTextColor="#817768"
        onChangeText={onChangeText}
      />
    </View>
  );
}
