import React from 'react';
import {Text, View} from 'react-native';

import {schemeStyles} from '../styles';

export const CorridorView: React.FC = () => {
  return (
    <View style={schemeStyles.corridor}>
      <Text style={schemeStyles.corridorCctv}> </Text>
      <Text style={schemeStyles.corridorArrow}>▲</Text>
      <Text style={schemeStyles.corridorText}> </Text>
      <Text style={schemeStyles.corridorArrow}>▼</Text>
      <Text style={schemeStyles.corridorCctv}> </Text>
    </View>
  );
};
