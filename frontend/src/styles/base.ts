import {StyleSheet, ViewStyle} from 'react-native';

export const cardShadow: ViewStyle = {
  shadowColor: '#000',
  shadowOffset: {width: 0, height: 1},
  shadowOpacity: 0.05,
  shadowRadius: 2,
  elevation: 2,
};

export const badgeShadow: ViewStyle = {
  shadowColor: '#000',
  shadowOffset: {width: 0, height: 1},
  shadowOpacity: 0.05,
  shadowRadius: 2,
  elevation: 1,
};

export const colors = {
  // Фоны
  bgScreen: '#FDF9EE',
  bgMainContainer: '#F7F0DE',
  bgCard: '#FFFFFF',
  bgCardInner: '#FBF8EE',
  bgInput: '#F7F3E8',
  bgIconBox: '#F8F5EE',
  bgImagePlaceholder: '#E5E5E5',
  bgBadgeAvail: 'rgba(248, 245, 238, 0.95)',
  bgBottomNav: 'rgba(250, 248, 242, 0.95)',
  bgNavActive: '#EBD9B8',
  bgButtonChoose: '#E8D7B7',
  bgButtonPrimary: '#E2CDA6',
  bgButtonSecondary: '#E8D7B7',
  avatarBg: '#F2DFCC',

  // Границы
  borderCard: '#EDE7D8',
  borderInput: '#D4C9A8',
  borderBadge: '#D8CFBE',
  borderDivider: '#F0E9DC',
  borderNav: '#E8DFCF',
  borderTag: '#DED5C2',

  // Текст
  textMain: '#2D2926',
  textHeader: '#463C2C',
  textMuted: '#7A746B',
  textAddress: '#4B4337',
  textBadgeLabel: '#8B8070',
  textPrice: '#6B5B3E',
  textButtonChoose: '#3E3424',
  textNavActive: '#352C1E',
  textNavInactive: '#6B6051',
  placeholder: '#817768',

  // Акценты и состояния
  primary: '#6C5C3D',
  primaryDark: '#463C2C',
  accent: '#DEC698',
  corridorBg: '#ECE8DD',
  corridorBorder: '#DFD7C8',
  error: '#BA1A1A',
  errorBg: '#FFDAD6',
  success: '#00732A',
  successBg: '#E7F6EC',
  divider: 'rgba(235, 230, 220, 0.8)',
  arrowMuted: '#988C7D',

  // Статусы
  statusActiveBg: '#F2EEE3',
  statusActiveText: '#4E4435',
  statusExpiringBg: '#FFDAD6',
  statusExpiringText: '#93000A',

  // Алиасы
  background: '#FDF9EE',
  cardBg: '#FFFFFF',
  cardBgSecondary: '#F7F0DE',
  border: '#EDE7D8',
  buttonPrimary: '#E2CDA6',
  buttonSecondary: '#6C5C3D',
  buttonSecondaryText: '#FFFFFF',
};

export const fonts = {
  family: 'Manrope-Regular',
  regular: 'Manrope-Regular',
  medium: 'Manrope-Medium',
  semiBold: 'Manrope-SemiBold',
  bold: 'Manrope-Bold',
  extraBold: 'Manrope-ExtraBold',
};

export const commonStyles = {
  cardShadow,
  badgeShadow,
};

export const baseStyles = StyleSheet.create({
  screenContainer: {
    flex: 1,
    backgroundColor: colors.bgMainContainer,
  },
  card: {
    backgroundColor: colors.bgCard,
    borderRadius: 32,
    padding: 20,
    ...cardShadow,
  },
  label: {
    fontFamily: fonts.semiBold,
    fontSize: 12,
    fontWeight: '600',
    color: colors.textMuted,
    textTransform: 'uppercase',
    letterSpacing: 0.48,
    marginBottom: 6,
  },
  inputBackground: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 52,
    backgroundColor: colors.bgInput,
    borderRadius: 15,
    paddingHorizontal: 14,
  },
  buttonPrimary: {
    height: 48,
    backgroundColor: colors.bgButtonPrimary,
    borderRadius: 9999,
    justifyContent: 'center',
    alignItems: 'center',
    ...badgeShadow,
  },
  buttonPrimaryText: {
    fontFamily: fonts.semiBold,
    fontSize: 14,
    fontWeight: '600',
    color: colors.textMain,
  },
});
