# Only the fixed grammar is listened for; dictation starts in a separate session.
SCRIPT = r"""
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Speech
$culture = [System.Globalization.CultureInfo]::GetCultureInfo('tr-TR')
$engine = [System.Speech.Recognition.SpeechRecognitionEngine]::new($culture)
try {
    $builder = [System.Speech.Recognition.GrammarBuilder]::new()
    $builder.Culture = $culture
    $words = [System.Speech.Recognition.Choices]::new([string[]]@('Jarvis','Hey Jarvis','Yamaç Jarvis'))
    $builder.Append($words)
    $engine.LoadGrammar([System.Speech.Recognition.Grammar]::new($builder))
    $engine.SetInputToDefaultAudioDevice()
    $until = [DateTime]::UtcNow.AddMinutes(10)
    while ([DateTime]::UtcNow -lt $until) {
        $heard = $engine.Recognize([TimeSpan]::FromSeconds(5))
        if ($heard -and $heard.Confidence -ge 0.75) {
            Write-Output 'WAKE'
            break
        }
    }
} finally { $engine.Dispose() }
"""
