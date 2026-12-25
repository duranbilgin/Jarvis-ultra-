"""Repeatable end-to-end text checks against independent date and decimal arithmetic.

No network, account, microphone or personal data. These variations exercise a small
number of supported command forms. Counts are cases, not numbers of features.
"""
from datetime import date, timedelta
from decimal import Decimal, ROUND_HALF_UP
from pathlib import Path
import random
import sys
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / 'windows'))
from yanki_engine import query


MONTHS = ('Ocak', 'Şubat', 'Mart', 'Nisan', 'Mayıs', 'Haziran', 'Temmuz',
          'Ağustos', 'Eylül', 'Ekim', 'Kasım', 'Aralık')
WEEKDAYS = ('Pazartesi', 'Salı', 'Çarşamba', 'Perşembe', 'Cuma', 'Cumartesi', 'Pazar')


def currency(value):
    return value.quantize(Decimal('0.01'), rounding=ROUND_HALF_UP)


def turkish_price(value):
    return format(value, ',.2f').translate(str.maketrans(',.', '.,'))


def label(day):
    return f'{day.day} {MONTHS[day.month-1]} {day.year} {WEEKDAYS[day.weekday()]}'


def shifted(day, amount, work):
    interval = timedelta(days=1 if amount >= 0 else -1)
    remaining = abs(amount)
    while remaining:
        day += interval
        if not work or day.weekday() < 5:
            remaining -= 1
    return day


class GeneratedCases(unittest.TestCase):
    def test_discounts_tax_and_equal_shares(self):
        # Compare the value at each stage, including fractional kuruş rounding.
        rng = random.Random(7129)
        for _ in range(1000):
            start = Decimal(rng.randint(100, 9999999)) / 100
            discount, tax, people = rng.randint(1, 90), rng.choice((1, 8, 10, 18, 20)), rng.randint(2, 12)
            price = currency(start * (100 - discount) / 100)
            gross = currency(price * (100 + tax) / 100)
            expected = [price, gross, currency(gross / people)]
            prompt = (f'{turkish_price(start)} TL’ye %{discount} indirim yap, '
                      f'sonra sonuca %{tax} KDV ekle ve kalanı {people} kişiye böl')
            with self.subTest(prompt=prompt):
                plan = query('think', prompt, today='2026-12-24')
                self.assertEqual(plan['kind'], 'plan', plan)
                self.assertEqual([part.get('unit') for part in plan['steps']], ['TL'] * 3, plan)
                self.assertEqual([Decimal(str(part['value'])) for part in plan['steps']], expected)

    def test_dates_and_workdays(self):
        days = [date(1904, 2, 28), date(1999, 12, 31), date(2000, 2, 29),
                date(2023, 12, 31), date(2024, 2, 29), date(2026, 12, 24),
                date(2038, 1, 19), date(2099, 12, 31), date(2100, 2, 28), date(2198, 8, 31)]
        for day in days:
            for work in (True, False):
                for delta in range(-25, 26):
                    if not delta:
                        continue
                    unit = 'iş günü' if work else 'gün'
                    direction = 'önce' if delta < 0 else 'sonra'
                    prompt = f'{abs(delta)} {unit} {direction} hangi gün'
                    with self.subTest(day=day, prompt=prompt):
                        result = query('think', prompt, today=day.isoformat())
                        self.assertEqual(result.get('answer'), label(shifted(day, delta, work)), result)

    def test_turkish_prices_and_source_provenance(self):
        rng = random.Random(991)
        for i in range(500):
            cents = [rng.randrange(100, 10_000_000) for _ in range(2)]
            titles = ['Atölye', 'Tedarikçi']
            docs = [dict(title=titles[j], text=('Örnek metin.\n' * (1 + (i + j) % 4)) +
                         f'Filtre fiyatı {turkish_price(Decimal(value)/100)} TL.') for j, value in enumerate(cents)]
            with self.subTest(prices=cents):
                result = query('compare', 'filtre fiyatı', sources=docs)
                self.assertEqual(result.get('differenceCents'), abs(cents[0]-cents[1]), result)
                self.assertEqual([hit['title'] for hit in result['evidence']], titles)
                for hit in result['evidence']:
                    source = docs[hit['source']]['text'].splitlines()
                    self.assertEqual(hit['excerpt'], source[hit['line']-1])

    def test_personal_phrases_stay_local(self):
        # One change to the personal dictionary must never leak to the next query.
        targets = ('saat', 'tarih', 'pil', 'bellek', 'disk', 'durum')
        for prefix in ('yola', 'işe', 'yürüyüşe', 'gezmeye', 'eve'):
            for suffix in ('hazır mıyım', 'çıkabilir miyim', 'vakit geldi mi', 'geçelim mi', 'gidecek miyiz'):
                phrase = f'{prefix} {suffix}'
                for target in targets:
                    example = {'phrase': phrase, 'target': target}
                    with self.subTest(example=example):
                        match = query('think', phrase, lessons=[example], today='2026-12-24')
                        self.assertTrue(match.get('personal'))
                        self.assertEqual((match['kind'], match['target']), ('facts', target))
                        other = query('think', phrase, lessons=[], today='2026-12-24')
                        self.assertFalse(other.get('personal'))

    def test_fictitious_records_never_get_today_by_default(self):
        for source in ('Başvuru', 'Muayene', 'Teslim', 'Fatura', 'Garanti', 'Kira',
                       'Ödeme', 'Sözleşme', 'Kargo', 'Vize'):
            for question in ('tarihine bakar mısın', 'tarihi nedir', 'tarihini söyle',
                             'tarihi hangi gün', 'tarihimi bul'):
                prompt = f'{source} {question}'
                with self.subTest(prompt=prompt):
                    answer = query('think', prompt, today='2026-12-24')
                    self.assertEqual(answer.get('tool'), 'arsiv', answer)
                    self.assertNotIn('2026', answer.get('answer', ''))


if __name__ == '__main__':
    unittest.main()
