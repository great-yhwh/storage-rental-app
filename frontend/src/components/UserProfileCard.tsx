import React from 'react';
import {Text, TouchableOpacity, View} from 'react-native';

import {ChevronIcon, PersonalDataIcon, ProfileScreenProfileIcon} from '../assets/icons';
import {profileStyles} from '../styles';

interface UserProfileCardProps {
  fullName: string;
  phone?: string;
  initials?: string;
  onPressEdit: () => void;
}

export const UserProfileCard: React.FC<UserProfileCardProps> = ({
  fullName,
  phone,
  initials,
  onPressEdit,
}) => {
  return (
    <View style={profileStyles.userCard}>
      <View style={profileStyles.userInfoRow}>
        <View style={profileStyles.avatarBox}>
          {initials ? (
            <Text style={profileStyles.avatarText}>{initials}</Text>
          ) : (
            <ProfileScreenProfileIcon width={28} height={28} />
          )}
        </View>
        <View style={profileStyles.userDetails}>
          <Text style={profileStyles.userName}>{fullName}</Text>
          {phone ? <Text style={profileStyles.userPhone}>{phone}</Text> : null}
        </View>
      </View>

      <TouchableOpacity
        style={profileStyles.editProfileBtn}
        onPress={onPressEdit}
        activeOpacity={0.8}>
        <View style={profileStyles.editProfileBtnLeft}>
          <PersonalDataIcon width={20} height={20} />
          <Text style={profileStyles.editProfileBtnText}>Личные данные</Text>
        </View>
        <ChevronIcon width={18} height={18} />
      </TouchableOpacity>
    </View>
  );
};
