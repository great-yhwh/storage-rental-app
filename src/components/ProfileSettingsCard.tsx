import React from 'react';
import {View, Text, TouchableOpacity, Linking, Alert} from 'react-native';
import {profileStyles} from '../styles/profileStyles';

interface ProfileSettingsCardProps {
    onPressPayment?: () => void;
    supportPhone?: string;
}

export default function ProfileSettingsCard({
    onPressPayment,
    supportPhone = '+7 (900) 000-00-00',
}: ProfileSettingsCardProps) {
    const handleSupportPress = () => {
    const rawPhone = supportPhone.replace(/\D/g, '');
Linking.openURL(`tel:+${rawPhone}`).catch(() => {
Alert.alert('Служба поддержки', `Номер телефона: ${supportPhone}`);
});
};

    return (
    <View style={profileStyles.settingsCard}>
                                            {/* Кнопка 1: Способы оплаты и чеки */}
    <TouchableOpacity
      style={profileStyles.settingsRow}
          onPress={onPressPayment}>
      <View style={profileStyles.settingsRowLeft}>
        <View style={profileStyles.settingsIconBox}>
          {/* eslint-disable-next-line react-native/no-inline-styles */}
        <Text style={{fontSize: 16}}>💳</Text>
        </View>
        <View style={profileStyles.settingsTextGroup}>
          <Text style={profileStyles.settingsTextMain}>
            Способы оплаты и чеки
          </Text>
          <Text style={profileStyles.settingsTextSub}>
            Управление картами
          </Text>
        </View>
      </View>
      <Text style={profileStyles.arrowIcon}>➔</Text>
    </TouchableOpacity>

    {/* Кнопка 2: Служба поддержки */}
    <TouchableOpacity
      style={profileStyles.settingsRow}
          onPress={handleSupportPress}>
      <View style={profileStyles.settingsRowLeft}>
      <View style={profileStyles.settingsIconBox}>
        {/* eslint-disable-next-line react-native/no-inline-styles */}
      <Text style={{fontSize: 16}}>🎧</Text>
      </View>
      <View style={profileStyles.settingsTextGroup}>
      <Text style={profileStyles.settingsTextMain}>
      Служба поддержки
      </Text>
      <Text style={profileStyles.settingsTextSub}>{supportPhone}</Text>
      </View>
      </View>
      <Text style={profileStyles.arrowIcon}>➔</Text>
    </TouchableOpacity>
    </View>
    );
}
