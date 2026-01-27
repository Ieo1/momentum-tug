package com.example.momentumtug.utility.DataManager;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class SensorViewModel extends ViewModel {

    private final MutableLiveData<Float> freqAcel = new MutableLiveData<>(0f);
    private final MutableLiveData<Float> freqGyro = new MutableLiveData<>(0f);

    private long ultimoTimestampAcel = -1;
    private long ultimoTimestampGyro = -1;

    public LiveData<Float> getFreqAcel() {
        return freqAcel;
    }

    public LiveData<Float> getFreqGyro() {
        return freqGyro;
    }

    public void processarEventoAcel(long timestampAtual) {
        if (ultimoTimestampAcel != -1) {
            long intervalo = timestampAtual - ultimoTimestampAcel;
            double intervaloSegundos = intervalo / 1_000_000_000.0;
            if (intervaloSegundos > 0) {
                float frequencia = (float) (1.0 / intervaloSegundos);
                freqAcel.postValue(frequencia);
            }
        }
        ultimoTimestampAcel = timestampAtual;
    }

    public void processarEventoGyro(long timestampAtual) {
        if (ultimoTimestampGyro != -1) {
            long intervalo = timestampAtual - ultimoTimestampGyro;
            double intervaloSegundos = intervalo / 1_000_000_000.0;
            if (intervaloSegundos > 0) {
                float frequencia = (float) (1.0 / intervaloSegundos);
                freqGyro.postValue(frequencia);
            }
        }
        ultimoTimestampGyro = timestampAtual;
    }

    public void resetar() {
        ultimoTimestampAcel = -1;
        ultimoTimestampGyro = -1;
        freqAcel.postValue(0f);
        freqGyro.postValue(0f);
    }
}


