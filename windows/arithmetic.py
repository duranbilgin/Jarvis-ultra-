"""Small decimal arithmetic grammar. Only numbers and four operations are accepted."""
from decimal import Decimal, DecimalException, localcontext
import re


def calculate(text):
    s=re.sub(r'^(?:sohbet )?(?:hesapla )?', '', text.strip().lower().rstrip('?'))
    s=re.sub(r' (kaç|kaçtır|eder|kaç eder)$','',s)
    for word,sign in [('artı','+'),('eksi','-'),('bölü','/'),('çarpı','*')]:
        s=s.replace(' '+word+' ',sign)
    s=s.translate(str.maketrans('×÷x,','*/*.'))
    if not re.fullmatch(r'[0-9+*/(). -]+',s) or not re.search(r'[+*/-]',s) or not re.search('[0-9]',s):
        return None
    if len(s)>100 or re.search(r'[0-9] +[0-9]',s):
        return 'İşlemi daha kısa ve açık yazar mısın?'
    tokens=re.findall(r'[0-9.]+|[^0-9. ]',s)
    def atom():
        if not tokens:
            raise ValueError()
        first=tokens.pop(0)
        if first=='(':
            number=expression(0)
            if not tokens or tokens.pop(0)!=')':
                raise ValueError()
            return number
        if first in ('+','-'):
            return atom() if first=='+' else -atom()
        if len(first)>24:
            raise ValueError()
        return Decimal(first)
    def expression(priority):
        value=atom()
        while tokens and tokens[0]!=')':
            op=tokens[0]
            if op not in ('+','-','*','/'):
                raise ValueError()
            rank=1 if op in '+-' else 2
            if rank<=priority:
                break
            tokens.pop(0)
            rhs=expression(rank)
            if op=='/':
                if not rhs:
                    raise ZeroDivisionError()
                value/=rhs
            elif op=='*':
                value*=rhs
            elif op=='+':
                value+=rhs
            else:
                value-=rhs
        return value
    try:
        with localcontext() as ctx:
            ctx.prec=34
            result=expression(0)
            if tokens:
                raise ValueError()
            return format(result.normalize(),'f').replace('.',',')
    except ZeroDivisionError:
        return 'Sıfıra bölme tanımsız.'
    except (ValueError,DecimalException):
        return 'İşlem anlaşılmadı. Sayıları ve parantezleri kontrol et.'
