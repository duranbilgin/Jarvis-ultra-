"""Synthetic network responses only. The packaged app tests run the real offline models."""
from datetime import datetime,timezone
from decimal import Decimal
from unittest import TestCase
from unittest.mock import patch
import json
import research
import local_tools


class WorkspaceTools(TestCase):
    def test_en_tr(self):
        self.assertEqual(local_tools.parse_translation("Türkçeye çevir: Hello"),('entr','Hello'))
        self.assertEqual(local_tools.parse_translation("çevir İngilizceye Günaydın"),('tren','Günaydın'))
        self.assertIsNone(local_tools.parse_translation("İngilizce kitap ara"))
        self.assertIsNone(local_tools.parse_translation("Fransızcaya çevir Merhaba"))
        for pair,value in [('entr',' '),('xx','test'),('tren','a'*4001)]:
            with self.assertRaises(ValueError):
                local_tools.translate(pair,value)

    def test_web_is_explicit(self):
        self.assertEqual(research.explicit('Araştır bana uzayı anlat'),'bana uzayı anlat')
        self.assertEqual(research.plan('bana uzayı anlat').term,'uzay')
        self.assertIsNone(research.explicit('not al araştır deneme'))
        self.assertIsNone(research.explicit('araştırmalar'))
        with self.assertRaises(ValueError):research.plan('http://example.com')
        for uri in ('http://www.ntv.com.tr/','https://www.ntv.com.tr.example.com/','https://tr.wikipedia.org@localhost/'):
            with self.assertRaises(ValueError):research.download(uri)

    def test_money_never_sent(self):
        value=research.plan('245,50 euro kaç TL?')
        self.assertEqual(value.amount,Decimal('245.50'))
        self.assertIn('245.50',value.review)
        def get(url):
            self.assertEqual(url,'https://api.frankfurter.dev/v1/latest?base=EUR&symbols=TRY')
            return '{"amount":1,"base":"EUR","date":"2026-03-05","rates":{"TRY":51.25}}'
        reply=research.lookup(value,get)
        self.assertIn('12581,88 TL',reply)
        self.assertIn('05.03.2026',reply)
        with self.assertRaises(ValueError):
            research.lookup(value,lambda _ :get('https://api.frankfurter.dev/v1/latest?base=EUR&symbols=TRY').replace('EUR','GBP'))

    def test_weather(self):
        plan=research.plan("İzmir'de bugün hava nasıl?")
        self.assertEqual(plan.term,'İzmir')
        urls=[]
        def get(url):
            urls.append(url)
            if len(urls)==1:
                return json.dumps(dict(results=[dict(name='İzmir',latitude=38.42,longitude=27.14)]))
            return json.dumps(dict(current=dict(temperature_2m=25,wind_speed_10m=9,time='2026-04-16T13:15'),
                daily=dict(temperature_2m_max=[28,30],temperature_2m_min=[15,18],precipitation_probability_max=[3,15])))
        reply=research.lookup(plan,get)
        self.assertIn('25 °C',reply)
        self.assertIn('%15',reply)
        self.assertIn('latitude=38.42&longitude=27.14',urls[-1])

    def test_identity_requires_matching_page(self):
        plan=research.plan('Aras Bulut İynemli kimdir?')
        self.assertTrue(plan.person)
        def article(title):
            return json.dumps(dict(query=dict(pages=[dict(title=title,pageid=123,ns=0,extract='Oyuncu.') ])))
        self.assertIn('curid=123',research.lookup(plan,lambda _:article('Aras Bulut İynemli')))
        self.assertNotIn('Oyuncu',research.lookup(plan,lambda _:article('Aras Bulut')))

    def test_headlines_have_dates_and_matching_domains(self):
        now=datetime(2026,5,1,13,tzinfo=timezone.utc)
        def feed(url):
            if 'ntv' in url:raise OSError()
            item='<item><title>Gelişme</title><pubDate>Fri, 01 May 2026 10:30:00 GMT</pubDate><link>https://www.trthaber.com/haber/1</link></item>'
            return '<rss><channel>'+item+item.replace('trthaber','example').replace('Gelişme','Başka')+item.replace('2026','2010').replace('Gelişme','Eski')+'</channel></rss>'
        reply=research.lookup(research.plan('Güncel teknoloji haberleri'),feed,now)
        self.assertIn('13:30',reply)
        self.assertIn('Gelişme',reply)
        self.assertNotIn('Başka',reply)
        self.assertNotIn('Eski',reply)
        self.assertIn('İkinci kaynaktan',reply)
        with self.assertRaises(ValueError):research.headlines('<!DOCTYPE rss><rss/>','www.ntv.com.tr',now)

    @patch('local_tools.read_image',return_value='JARVIS 2057')
    @patch('assistant.urllib.request.build_opener')
    def test_default_recognition_uses_no_service(self,network,reader):
        from assistant import chat
        with patch.dict('os.environ',{},clear=True):
            self.assertIn('2057',chat('görseli yorumla',b'local'))
        reader.assert_called_once_with(b'local')
        network.assert_not_called()
