from io import BytesIO
import json
import time
from unittest import TestCase
from unittest.mock import patch
import urllib.error
import cloud_chat as cloud


class Response(BytesIO):
    status = 200


def event(value):
    return b'data: '+json.dumps(value, ensure_ascii=False).encode('utf-8')+b'\r\n\r\n'


def part(content):
    return event(dict(model=cloud.MODELS[0],choices=[dict(delta=dict(content=content))]))


DONE = b'data: [DONE]\n\n'
ANSWER = b': waiting\r\n\r\n'+event(dict(choices=[dict(delta={'reasoning_content': 'secret'})]))+part('Ay')+part(' ışığı')+DONE


class CloudTests(TestCase):
    def test_comparison_is_separate(self):
        for model in cloud.MODELS + cloud.SECONDARY:
            data=json.loads(cloud.request('aynı soru',model).data)
            choices={cloud.family(m) for m in data['models']}
            self.assertEqual(choices, set(cloud.FAMILIES) - {cloud.family(model)})
            self.assertNotIn(model,data['models'])
            self.assertTrue(all(m in cloud.MODELS+cloud.SECONDARY for m in data['models']))
            self.assertEqual(data['messages'][1:], [dict(role='user',content='aynı soru')])
        with self.assertRaises(cloud.ChatError):cloud.request('test','unknown')
        self.assertEqual(cloud.readable('## Başlık\n- **Liste**'),'Başlık\n• Liste')
        self.assertEqual(cloud.readable('`**abc**`'),'`**abc**`')
        self.assertIn('kabul etmiyor',cloud.error_for(403))

    def test_second_opinion_verifies_returned_model_before_display(self):
        self.assertFalse(cloud.can_compare('Gemma-Qwen'))
        self.assertEqual(cloud.alternatives('Qwen4-35B-A3B'),'Gemma veya Llama')
        self.assertEqual(tuple(json.loads(cloud.request('soru').data)['models']),cloud.MODELS)
        for name in ('Qwen3.8-Flash-Next', 'not-known', '', None):
            body = event(dict(model=name,choices=[dict(delta=dict(content='Gösterme'))]))+DONE
            with self.assertRaisesRegex(cloud.ChatError,cloud.UNVERIFIED):
                cloud.Turn('Qwen4-35B-A3B').read(Response(body), self.fail, time.monotonic()+3)
        valid = event(dict(model=cloud.SECONDARY[0],choices=[dict(delta=dict(content='Yanıt'))]))+DONE
        self.assertEqual(cloud.Turn('Qwen4-35B-A3B').read(Response(valid),lambda _:True,time.monotonic()+3),'Yanıt')

    def test_no_account_history_or_tools(self):
        req=cloud.request('Merhaba')
        self.assertEqual(req.full_url,'https://oai.aihorde.net/v1/chat/completions')
        self.assertEqual(req.get_method(),'POST')
        self.assertNotIn('Authorization',req.headers)
        self.assertNotIn('X-api-key',req.headers)
        data=json.loads(req.data)
        self.assertEqual(data['messages'],[dict(role='system',content=cloud.SYSTEM),dict(role='user',content='Merhaba')])
        self.assertTrue(data['horde']['trusted_workers'])
        self.assertTrue(data['horde']['validated_backends'])
        self.assertFalse(data['horde']['include_reasoning'])
        self.assertEqual(data['horde']['context_fit'],'reject')
        self.assertNotIn('tools',data)
        self.assertIsNone(cloud.NoRedirect().redirect_request(req,None,307,None,{},'https://example.org'))

    @patch('cloud_chat.urllib.request.build_opener')
    def test_utf8_stream_and_comments(self,opener):
        client=cloud.Turn()
        previews=[]
        response=Response(ANSWER)
        opener.return_value.open.return_value=response
        self.assertEqual('Ay ışığı',client.send('Ay neden parlar?',previews.append))
        self.assertEqual(previews,['Ay','Ay ışığı'])
        self.assertEqual(client.model,'gemma-4-12B-it')
        self.assertTrue(response.closed)

    @patch('cloud_chat.urllib.request.build_opener')
    def test_refusals_are_not_retried(self,opener):
        for code in [301,307,400,401,402,413,429,503]:
            opener.reset_mock()
            opener.return_value.open.side_effect=urllib.error.HTTPError(cloud.URL,code,'private',{},None)
            with self.assertRaises(cloud.ChatError) as e:cloud.Turn().send('Merhaba',self.fail)
            self.assertNotIn('private',str(e.exception))
            opener.return_value.open.assert_called_once()

    @patch('cloud_chat.urllib.request.build_opener')
    def test_stop_or_bad_length_does_not_send(self,opener):
        for text in ['  ','ü'*4001]:
            with self.assertRaises(cloud.ChatError):cloud.Turn().send(text,self.fail)
        turn=cloud.Turn()
        turn.stop()
        with self.assertRaises(cloud.ChatError):turn.send('Merhaba',self.fail)
        opener.return_value.open.assert_not_called()

    def test_cutoff_error_and_tool_deltas_do_not_succeed(self):
        for data in [part('kısmi'),b'a'*131073,DONE,event(dict(error=dict(message='private')))+DONE,
               event(dict(choices=[dict(delta=dict(tool_calls=[{}]))]))+DONE]:
            with self.assertRaises(cloud.ChatError) as e:
                cloud.Turn().read(Response(data),lambda _:True,time.monotonic()+3)
            self.assertNotIn('private',str(e.exception))
        with self.assertRaises(cloud.ChatError):cloud.Turn().read(Response(ANSWER),self.fail,0)
        with self.assertRaises(cloud.ChatError):cloud.Turn().read(Response(ANSWER),lambda _:False,time.monotonic()+3)

    def test_explicit_online_only(self):
        for text in ['çevrimiçi','CEVRIMICI','ÇEVRİM İÇİ','online sohbet','çevrimiçi yapay zekâ']:
            self.assertEqual(cloud.explicit(text+' Sor'), 'Sor')
        for text in ['araştır Ankara','bilgisayarı kilitle','çevrimiçinde','notlarımı oku']:
            self.assertIsNone(cloud.explicit(text))

    def test_phone_bridge_never_uses_remote_cloud(self):
        import sharing
        with patch('cloud_chat.Turn.send') as send,patch('assistant.embedded.ready',return_value=False),patch('assistant.urllib.request.build_opener') as opener:
            opener.return_value.open.side_effect=OSError('missing')
            self.assertIn('hazır değil',sharing.answer('Bir cümle yaz'))
            send.assert_not_called()
            self.assertEqual(opener.return_value.open.call_args.args[0].full_url,'http://127.0.0.1:11434/api/chat')
