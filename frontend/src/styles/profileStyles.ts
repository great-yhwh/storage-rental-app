import {StyleSheet} from 'react-native';

import {badgeShadow, cardShadow, colors, fonts} from './base';

export const profileStyles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.bgMainContainer,
  },
  scrollContent: {
    paddingHorizontal: 16,
    paddingBottom: 112,
  },

  // --- ХЭДЕР ---
  header: {
    height: 88,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingTop: 40,
    paddingHorizontal: 4,
    paddingBottom: 8,
  },
  headerLeft: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  headerIcon: {
    fontSize: 22,
    marginRight: 10,
  },
  headerTitle: {
    fontFamily: fonts.bold,
    fontSize: 24,
    fontWeight: '700',
    lineHeight: 32,
    letterSpacing: -0.6,
    color: colors.textHeader,
  },
  notifButton: {
    width: 40,
    height: 40,
    borderRadius: 16,
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: colors.borderCard,
    justifyContent: 'center',
    alignItems: 'center',
    position: 'relative',
    ...cardShadow,
  },
  notifIcon: {
    fontSize: 18,
  },
  notifBadge: {
    position: 'absolute',
    top: 9,
    right: 9,
    width: 8,
    height: 8,
    borderRadius: 4,
    backgroundColor: colors.error,
  },

  // --- КАРТОЧКА ПРОФИЛЯ ---
  userCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 24,
    borderWidth: 1,
    borderColor: colors.borderCard,
    padding: 20,
    gap: 16,
    marginBottom: 16,
    ...cardShadow,
  },
  userInfoRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  avatarBox: {
    width: 56,
    height: 56,
    borderRadius: 16,
    backgroundColor: colors.avatarBg,
    justifyContent: 'center',
    alignItems: 'center',
    ...badgeShadow,
  },
  avatarText: {
    fontFamily: fonts.bold,
    fontSize: 18,
    fontWeight: '700',
    lineHeight: 28,
    color: colors.textHeader,
  },
  userDetails: {
    flex: 1,
    marginLeft: 16,
    gap: 2,
  },
  userName: {
    fontFamily: fonts.bold,
    fontSize: 17,
    fontWeight: '700',
    lineHeight: 26,
    color: '#2C261E',
  },
  userPhone: {
    fontFamily: fonts.regular,
    fontSize: 13.5,
    lineHeight: 20,
    color: '#786E60',
  },
  editProfileBtn: {
    height: 47,
    backgroundColor: colors.bgCardInner,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: colors.borderCard,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 16,
  },
  editProfileBtnLeft: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  editProfileBtnIcon: {
    fontSize: 16,
  },
  editProfileBtnText: {
    fontFamily: fonts.semiBold,
    fontSize: 14,
    fontWeight: '600',
    lineHeight: 21,
    color: '#373229',
  },
  arrowIcon: {
    fontSize: 13,
    color: colors.arrowMuted,
  },

  // --- СЕКЦИЯ "МОИ КЛАДОВКИ" ---
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 4,
    marginBottom: 10,
    marginTop: 8,
  },
  sectionTitle: {
    fontFamily: fonts.bold,
    fontSize: 15,
    fontWeight: '700',
    lineHeight: 22,
    letterSpacing: -0.375,
    color: colors.textHeader,
  },
  rentCard: {
    height: 78,
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: colors.borderCard,
    paddingHorizontal: 16,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 10,
    ...cardShadow,
  },
  rentCardLeft: {
    flexDirection: 'row',
    alignItems: 'center',
    flex: 1,
  },
  rentIconBox: {
    width: 44,
    height: 44,
    borderRadius: 12,
    backgroundColor: colors.bgIconBox,
    borderWidth: 1,
    borderColor: colors.borderCard,
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 14,
  },
  rentEmoji: {
    fontSize: 18,
  },
  rentDetails: {
    flex: 1,
    gap: 1,
  },
  rentTitle: {
    fontFamily: fonts.bold,
    fontSize: 15,
    fontWeight: '700',
    lineHeight: 22,
    color: '#2C261E',
  },
  rentSub: {
    fontFamily: fonts.regular,
    fontSize: 12.5,
    lineHeight: 19,
    color: '#786E60',
  },
  rentRight: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  statusBadgeActive: {
    paddingVertical: 3.5,
    paddingHorizontal: 10,
    backgroundColor: '#F2EEE3',
    borderWidth: 1,
    borderColor: '#DED5C2',
    borderRadius: 10,
  },
  statusTextActive: {
    fontFamily: fonts.semiBold,
    fontSize: 11.5,
    fontWeight: '600',
    lineHeight: 17,
    color: '#4E4435',
  },
  statusBadgeExpiring: {
    paddingVertical: 3.5,
    paddingHorizontal: 10,
    backgroundColor: '#FFDAD6',
    borderRadius: 10,
  },
  statusTextExpiring: {
    fontFamily: fonts.semiBold,
    fontSize: 11.5,
    fontWeight: '600',
    lineHeight: 17,
    color: '#93000A',
  },

  // --- КАРТОЧКА НАСТРОЕК (ProfileSettingsCard) ---
  settingsCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 24,
    borderWidth: 1,
    borderColor: colors.borderCard,
    padding: 8,
    gap: 4,
    marginTop: 6,
    ...cardShadow,
  },
  settingsRow: {
    height: 63,
    borderRadius: 16,
    paddingHorizontal: 12,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  settingsRowLeft: {
    flexDirection: 'row',
    alignItems: 'center',
    flex: 1,
  },
  settingsIconBox: {
    width: 36,
    height: 36,
    borderRadius: 12,
    backgroundColor: colors.bgIconBox,
    borderWidth: 1,
    borderColor: colors.borderCard,
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 12,
  },
  settingsEmoji: {
    fontSize: 16,
  },
  settingsTextGroup: {
    flex: 1,
  },
  settingsTextMain: {
    fontFamily: fonts.bold,
    fontSize: 13.5,
    fontWeight: '700',
    lineHeight: 20,
    color: '#2C261E',
  },
  settingsTextSub: {
    fontFamily: fonts.regular,
    fontSize: 11.5,
    lineHeight: 17,
    color: '#786E60',
  },

  // --- ВЫХОД ИЗ АККАУНТА ---
  logoutBtn: {
    height: 51,
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: colors.borderCard,
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    marginTop: 20,
    gap: 8,
    ...cardShadow,
  },
  logoutIcon: {
    fontSize: 15,
  },
  logoutBtnText: {
    fontFamily: fonts.bold,
    fontSize: 14,
    fontWeight: '700',
    lineHeight: 21,
    color: '#786E60',
  },

  avatarIconFallback: {
    fontSize: 24,
    color: colors.primary,
  },

  emptyBookingsBox: {
    paddingVertical: 24,
    alignItems: 'center',
    justifyContent: 'center',
  },

  emptyBookingsText: {
    fontFamily: fonts.medium,
    fontSize: 14,
    color: colors.textMuted,
    textAlign: 'center',
  },
});
