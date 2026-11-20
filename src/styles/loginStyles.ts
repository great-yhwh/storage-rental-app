import {StyleSheet} from 'react-native';
import {colors} from './base';

export const loginStyles = StyleSheet.create({
  container: {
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
    letterSpacing: -0.6,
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
  passwordInputContainer: {
    position: 'relative',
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
  forgotPasswordWrapper: {
    alignSelf: 'flex-end',
    marginTop: 4,
  },
  forgotPasswordText: {
    fontSize: 12,
    fontWeight: '600',
    color: colors.textMuted,
    letterSpacing: 0.48,
  },
  footerRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    marginTop: 24,
    gap: 4,
  },
  footerText: {
    fontSize: 14,
    color: colors.textMuted,
  },
  registerLink: {
    fontSize: 16,
    fontWeight: '600',
    color: colors.textMain,
  },
});
