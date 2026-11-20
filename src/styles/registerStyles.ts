import {StyleSheet} from 'react-native';
import {colors} from './base';

export const registerStyles = StyleSheet.create({
  scrollContent: {
    paddingHorizontal: 16,
    paddingTop: 16,
    paddingBottom: 40,
  },
  headerTitle: {
    fontSize: 24,
    fontWeight: '700',
    color: colors.textMain,
    textAlign: 'center',
    letterSpacing: -0.6,
  },
  titleBlock: {
    marginTop: 12,
    marginBottom: 20,
    paddingHorizontal: 4,
  },
  heading1: {
    fontSize: 24,
    fontWeight: '700',
    color: colors.textMain,
    marginBottom: 4,
  },
  subtitle: {
    fontSize: 14,
    color: colors.textMuted,
    lineHeight: 20,
  },
  formCard: {
    gap: 16,
  },
  fieldGroup: {
    width: '100%',
  },
  phonePrefix: {
    flexDirection: 'row',
    alignItems: 'center',
    borderRightWidth: 1,
    borderRightColor: 'rgba(235, 230, 220, 0.8)',
    paddingRight: 10,
    marginRight: 10,
  },
  flagText: {
    fontSize: 17,
    marginRight: 4,
  },
  codeText: {
    fontSize: 16,
    fontWeight: '600',
    color: colors.textMain,
  },
  input: {
    flex: 1,
    fontSize: 16,
    fontWeight: '600',
    color: colors.textMain,
    padding: 0,
  },
  eyeButton: {
    position: 'absolute',
    right: 14,
    top: 14,
  },
  eyeText: {
    fontSize: 12,
    color: colors.textMuted,
    fontWeight: '600',
  },
  termsContainer: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 12,
    marginTop: 4,
  },
  checkbox: {
    width: 13,
    height: 13,
    backgroundColor: '#6C5C3D',
    borderRadius: 2.5,
    marginTop: 3,
  },
  termsText: {
    flex: 1,
    fontSize: 13,
    lineHeight: 18,
    color: colors.textMuted,
  },
  footerRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    marginTop: 16,
    gap: 6,
  },
  footerText: {
    fontSize: 14,
    color: colors.textMuted,
  },
  linkText: {
    fontSize: 14,
    fontWeight: '600',
    color: colors.textMain,
    textDecorationLine: 'underline',
  },
});
