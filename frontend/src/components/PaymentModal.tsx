import React, {useEffect, useRef, useState} from 'react';
import {
  ActivityIndicator,
  Animated,
  Dimensions,
  KeyboardAvoidingView,
  Modal,
  PanResponder,
  Platform,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  TouchableWithoutFeedback,
  View,
} from 'react-native';

import {BankCardIcon, CheckIcon} from '../assets/icons';
import {fonts} from '../styles';

const {height: SCREEN_HEIGHT} = Dimensions.get('window');
const DISMISS_THRESHOLD = 80;

interface PaymentModalProps {
  visible: boolean;
  onClose: () => void;
  unitNumber: string;
  amountToPay: number;
  submitting: boolean;
  onPay: () => void;
}

export default function PaymentModal({
  visible,
  onClose,
  unitNumber,
  amountToPay,
  submitting,
  onPay,
}: PaymentModalProps) {
  const [cardNumber, setCardNumber] = useState('2200 1234 5678 9010');
  const [cardExpiry, setCardExpiry] = useState('12/28');
  const [cardCvv, setCardCvv] = useState('777');

  const panY = useRef(new Animated.Value(0)).current;

  // Сбрасываем смещение только при открытии окна
  useEffect(() => {
    if (visible) {
      panY.setValue(0);
    }
  }, [visible, panY]);

  const handleFormatCardNumber = (text: string) => {
    const cleaned = text.replace(/\D/g, '').slice(0, 16);
    const parts = cleaned.match(/.{1,4}/g);
    setCardNumber(parts ? parts.join(' ') : cleaned);
  };

  const handleFormatExpiry = (text: string) => {
    const cleaned = text.replace(/\D/g, '').slice(0, 4);
    if (cleaned.length >= 3) {
      setCardExpiry(`${cleaned.slice(0, 2)}/${cleaned.slice(2, 4)}`);
    } else {
      setCardExpiry(cleaned);
    }
  };

  const panResponder = useRef(
    PanResponder.create({
      onStartShouldSetPanResponder: () => true,
      onMoveShouldSetPanResponder: (_, gestureState) => {
        return gestureState.dy > 2 && Math.abs(gestureState.dy) > Math.abs(gestureState.dx);
      },
      onPanResponderMove: (_, gestureState) => {
        if (gestureState.dy > 0) {
          panY.setValue(gestureState.dy);
        }
      },
      onPanResponderRelease: (_, gestureState) => {
        if (gestureState.dy > DISMISS_THRESHOLD || gestureState.vy > 0.5) {
          // Плавно смахиваем карточку полностью за пределы экрана
          Animated.timing(panY, {
            toValue: SCREEN_HEIGHT,
            duration: 220,
            useNativeDriver: false,
          }).start(() => {
            onClose();
          });
        } else {
          // Возвращаем на место с эффектом пружины
          Animated.spring(panY, {
            toValue: 0,
            damping: 20,
            stiffness: 250,
            useNativeDriver: false,
          }).start();
        }
      },
    }),
  ).current;

  // Плавное затухание затемнения при свайпе вниз
  const backdropOpacity = panY.interpolate({
    inputRange: [0, SCREEN_HEIGHT * 0.4],
    outputRange: [1, 0],
    extrapolate: 'clamp',
  });

  return (
    <Modal
      visible={visible}
      transparent
      animationType="fade"
      onRequestClose={() => !submitting && onClose()}>
      <View style={styles.overlay}>
        {/* Затемнение с анимацией затухания */}
        <Animated.View style={[styles.backdrop, {opacity: backdropOpacity}]}>
          <TouchableWithoutFeedback onPress={() => !submitting && onClose()}>
            <View style={StyleSheet.absoluteFillObject} />
          </TouchableWithoutFeedback>
        </Animated.View>

        <KeyboardAvoidingView
          behavior={Platform.OS === 'ios' ? 'padding' : undefined}
          style={styles.keyboardView}>
          <Animated.View
            style={[
              styles.sheetContainer,
              {
                transform: [{translateY: panY}],
              },
            ]}>
            {/* Область для свайпа вниз */}
            <View {...panResponder.panHandlers} style={styles.dragArea}>
              <View style={styles.handleBar} />
              <View style={styles.header}>
                <Text style={styles.subtitle}>Оплата бронирования бокса {unitNumber}</Text>
                <Text style={styles.amountText}>{amountToPay.toLocaleString('ru-RU')} ₽</Text>
              </View>
            </View>

            <View style={styles.cardBox}>
              <View style={styles.fieldGroup}>
                <Text style={styles.fieldLabel}>Номер карты</Text>
                <View style={styles.inputWrapper}>
                  <BankCardIcon width={20} height={20} />
                  <TextInput
                    style={styles.input}
                    value={cardNumber}
                    onChangeText={handleFormatCardNumber}
                    placeholder="0000 0000 0000 0000"
                    placeholderTextColor="#9C9488"
                    keyboardType="numeric"
                    maxLength={19}
                  />
                </View>
              </View>

              <View style={styles.row}>
                <View style={[styles.fieldGroup, {flex: 1, marginRight: 12}]}>
                  <Text style={styles.fieldLabel}>Срок (ММ/ГГ)</Text>
                  <TextInput
                    style={styles.inputSimple}
                    value={cardExpiry}
                    onChangeText={handleFormatExpiry}
                    placeholder="12/28"
                    placeholderTextColor="#9C9488"
                    keyboardType="numeric"
                    maxLength={5}
                  />
                </View>

                <View style={[styles.fieldGroup, {flex: 1}]}>
                  <Text style={styles.fieldLabel}>CVC / CVV</Text>
                  <TextInput
                    style={styles.inputSimple}
                    value={cardCvv}
                    onChangeText={t => setCardCvv(t.replace(/\D/g, '').slice(0, 3))}
                    placeholder="777"
                    placeholderTextColor="#9C9488"
                    keyboardType="numeric"
                    secureTextEntry
                    maxLength={3}
                  />
                </View>
              </View>
            </View>

            <View style={styles.testBadge}>
              <CheckIcon width={14} height={14} />
              <Text style={styles.testBadgeText}>
                Тестовый режим: карта заполнена автоматически
              </Text>
            </View>

            <TouchableOpacity
              style={[styles.payButton, submitting && styles.payButtonDisabled]}
              onPress={onPay}
              disabled={submitting}
              activeOpacity={0.85}>
              {submitting ? (
                <ActivityIndicator size="small" color="#FFFFFF" />
              ) : (
                <Text style={styles.payButtonText}>
                  Оплатить {amountToPay.toLocaleString('ru-RU')} ₽
                </Text>
              )}
            </TouchableOpacity>

            <TouchableOpacity style={styles.cancelButton} onPress={onClose} disabled={submitting}>
              <Text style={styles.cancelButtonText}>Отменить</Text>
            </TouchableOpacity>
          </Animated.View>
        </KeyboardAvoidingView>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  overlay: {
    flex: 1,
    backgroundColor: 'transparent',
    justifyContent: 'flex-end',
  },
  backdrop: {
    ...StyleSheet.absoluteFillObject,
    backgroundColor: 'rgba(0, 0, 0, 0.45)',
  },
  keyboardView: {
    width: '100%',
  },
  sheetContainer: {
    backgroundColor: '#FFFFFF',
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    paddingHorizontal: 24,
    paddingBottom: 36,
  },
  dragArea: {
    paddingTop: 12,
    paddingBottom: 8,
    alignItems: 'center',
    backgroundColor: 'transparent',
  },
  handleBar: {
    width: 44,
    height: 5,
    borderRadius: 3,
    backgroundColor: '#D1CBC1',
    alignSelf: 'center',
    marginBottom: 14,
  },
  header: {
    alignItems: 'center',
    marginBottom: 6,
  },
  subtitle: {
    fontFamily: fonts.medium,
    fontSize: 14,
    color: '#8B8171',
    marginBottom: 4,
  },
  amountText: {
    fontFamily: fonts.bold,
    fontSize: 28,
    color: '#2D2926',
  },
  cardBox: {
    backgroundColor: '#F8F6F2',
    borderRadius: 16,
    padding: 16,
    borderWidth: 1,
    borderColor: '#EFECE6',
    marginBottom: 14,
    marginTop: 6,
  },
  fieldGroup: {
    marginBottom: 12,
  },
  fieldLabel: {
    fontFamily: fonts.medium,
    fontSize: 12,
    color: '#7A7265',
    marginBottom: 6,
  },
  inputWrapper: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#E8E4DC',
    paddingHorizontal: 12,
    height: 46,
  },
  input: {
    flex: 1,
    marginLeft: 10,
    fontFamily: fonts.semiBold,
    fontSize: 15,
    color: '#2D2926',
    paddingVertical: 0,
  },
  row: {
    flexDirection: 'row',
  },
  inputSimple: {
    backgroundColor: '#FFFFFF',
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#E8E4DC',
    paddingHorizontal: 12,
    height: 46,
    fontFamily: fonts.semiBold,
    fontSize: 15,
    color: '#2D2926',
    textAlign: 'center',
  },
  testBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#F0EFEA',
    borderRadius: 8,
    paddingVertical: 8,
    paddingHorizontal: 12,
    marginBottom: 18,
  },
  testBadgeText: {
    fontFamily: fonts.medium,
    fontSize: 12,
    color: '#635B4D',
    marginLeft: 6,
  },
  payButton: {
    backgroundColor: '#463C2C',
    height: 52,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 10,
  },
  payButtonDisabled: {
    opacity: 0.65,
  },
  payButtonText: {
    fontFamily: fonts.bold,
    fontSize: 16,
    color: '#FFFFFF',
  },
  cancelButton: {
    height: 38,
    alignItems: 'center',
    justifyContent: 'center',
  },
  cancelButtonText: {
    fontFamily: fonts.medium,
    fontSize: 14,
    color: '#8B8171',
  },
});
