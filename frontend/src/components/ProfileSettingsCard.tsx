import React from 'react';
import {Linking, Text, TouchableOpacity, View} from 'react-native';

import {BankCardIcon, ChevronIcon, ManagerIcon, PhoneIcon} from '../assets/icons';
import {profileStyles} from '../styles';

interface ProfileSettingsCardProps {
  onPressPayment?: () => void;
  supportPhone?: string;
}

export default function ProfileSettingsCard({
  onPressPayment,
  supportPhone = '+7 (900) 000-00-00',
}: ProfileSettingsCardProps) {
  const handleCallSupport = () => {
    const rawNumber = supportPhone.replace(/\D/g, '');
    Linking.openURL(`tel:+${rawNumber}`);
  };

  return (
    <View style={profileStyles.settingsCard}>
      {/* Способы оплаты и чеки */}
      <TouchableOpacity
        style={profileStyles.settingsRow}
        onPress={onPressPayment}
        activeOpacity={0.7}>
        <View style={profileStyles.settingsRowLeft}>
          <View style={profileStyles.settingsIconBox}>
            <BankCardIcon width={24} height={24} />
          </View>
          <View style={profileStyles.settingsTextGroup}>
            <Text style={profileStyles.settingsTextMain}>Способы оплаты и чеки</Text>
            <Text style={profileStyles.settingsTextSub}>Привязанные карты, история</Text>
          </View>
        </View>
        <ChevronIcon width={18} height={18} />
      </TouchableOpacity>

      {/* Поддержка / Служба заботы */}
      <TouchableOpacity
        style={profileStyles.settingsRow}
        onPress={handleCallSupport}
        activeOpacity={0.7}>
        <View style={profileStyles.settingsRowLeft}>
          <View style={profileStyles.settingsIconBox}>
            <ManagerIcon width={24} height={24} />
          </View>
          <View style={profileStyles.settingsTextGroup}>
            <Text style={profileStyles.settingsTextMain}>Служба заботы</Text>
            <Text style={profileStyles.settingsTextSub}>{supportPhone}</Text>
          </View>
        </View>
        <PhoneIcon width={20} height={20} />
      </TouchableOpacity>
    </View>
  );
}
