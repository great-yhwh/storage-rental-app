import {StyleSheet} from 'react-native';

export const colors = {
  bgScreen: '#FDF9EE',
  bgMainContainer: '#F7F0DE',
  bgCard: '#FFFFFF',
  bgInput: '#F7F3E8',
  bgButtonPrimary: '#E2CDA6',
  bgButtonSecondary: '#E8D7B7',
  textMain: '#2D2926',
  textMuted: '#7A746B',
  textHeader: '#463C2C',
  borderInput: '#D4C9A8',
  borderCard: '#EDE7D8',
};

export const baseStyles = StyleSheet.create({
  screenContainer: {
    flex: 1,
    backgroundColor: colors.bgScreen,
  },
  card: {
    backgroundColor: colors.bgCard,
    borderRadius: 32,
    padding: 20,
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 1},
    shadowOpacity: 0.05,
    shadowRadius: 2,
    elevation: 2,
  },
  label: {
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
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 1},
    shadowOpacity: 0.05,
    shadowRadius: 2,
    elevation: 1,
  },
  buttonPrimaryText: {
    fontSize: 14,
    fontWeight: '600',
    color: colors.textMain,
  },
});
