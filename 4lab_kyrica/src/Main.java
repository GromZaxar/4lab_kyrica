import java.util.concurrent.CountDownLatch;

public class Main {

    private static volatile String lastWord = "";
    private static volatile String winner = "";
    private static final CountDownLatch startLatch = new CountDownLatch(1);
    private static final CountDownLatch endLatch = new CountDownLatch(2);

    public static void main(String[] args) {
        System.out.println("=== УСОВЕРШЕНСТВОВАННЫЙ СПОР: ЧТО ПОЯВИЛОСЬ СНАЧАЛА? ===\n");

        // Создаем потоки
        DebateParticipant chicken = new DebateParticipant("Курица", 8);
        DebateParticipant egg = new DebateParticipant("Яйцо", 8);

        Thread chickenThread = new Thread(chicken);
        Thread eggThread = new Thread(egg);

        // Устанавливаем имена потоков
        chickenThread.setName("Курица-поток");
        eggThread.setName("Яйцо-поток");

        System.out.println("Состояние потоков перед запуском:");
        System.out.println("Поток 'Курица' активен? " + chickenThread.isAlive());
        System.out.println("Поток 'Яйцо' активен? " + eggThread.isAlive());

        // Запускаем потоки
        chickenThread.start();
        eggThread.start();

        // Даем сигнал к началу спора
        startLatch.countDown();

        System.out.println("\n=== НАЧАЛО СПОРА ===\n");

        // Мониторинг состояния потоков во время выполнения
        Thread monitorThread = new Thread(() -> {
            try {
                for (int i = 0; i < 10; i++) {
                    Thread.sleep(200);
                    System.out.println("[Монитор] Состояние потоков:");
                    System.out.println("[Монитор] Курица активна? " + chickenThread.isAlive() +
                            " | Яйцо активно? " + eggThread.isAlive());

                    // Если оба потока завершились, выходим
                    if (!chickenThread.isAlive() && !eggThread.isAlive()) {
                        break;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        monitorThread.setDaemon(true);
        monitorThread.start();

        // Ожидаем завершения спора
        try {
            endLatch.await();
        } catch (InterruptedException e) {
            System.out.println("Ожидание было прервано!");
            Thread.currentThread().interrupt();
        }

        // Используем join() с таймаутом
        try {
            System.out.println("\nОжидаем завершения потока 'Курица'...");
            chickenThread.join(1000); // ждем максимум 1 секунду
            System.out.println("После join(1000): поток 'Курица' активен? " + chickenThread.isAlive());

            System.out.println("Ожидаем завершения потока 'Яйцо'...");
            eggThread.join(1000);
            System.out.println("После join(1000): поток 'Яйцо' активен? " + eggThread.isAlive());

        } catch (InterruptedException e) {
            System.out.println("Join был прерван!");
            Thread.currentThread().interrupt();
        }

        // Определяем победителя
        System.out.println("\n=== РЕЗУЛЬТАТ СПОРА ===");
        System.out.println("Последнее слово было: " + lastWord);

        if (winner.equals("Курица")) {
            System.out.println("РЕЗУЛЬТАТ: Курица появилась первой! (Курица сказала последнее слово)");
        } else if (winner.equals("Яйцо")) {
            System.out.println("РЕЗУЛЬТАТ: Яйцо появилось первым! (Яйцо сказало последнее слово)");
        } else {
            System.out.println("РЕЗУЛЬТАТ: Ничья! Спор продолжается...");
        }

        // Итоговая проверка isAlive()
        System.out.println("\nИтоговое состояние потоков:");
        System.out.println("Поток 'Курица' все еще активен? " + chickenThread.isAlive());
        System.out.println("Поток 'Яйцо' все еще активен? " + eggThread.isAlive());

        if (chickenThread.isAlive() || eggThread.isAlive()) {
            System.out.println("ВНИМАНИЕ: Некоторые потоки все еще активны!");
        }
    }

    // Класс участника спора
    static class DebateParticipant implements Runnable {
        private final String name;
        private final int maxArguments;

        public DebateParticipant(String name, int maxArguments) {
            this.name = name;
            this.maxArguments = maxArguments;
        }

        @Override
        public void run() {
            try {
                // Ждем сигнала к началу
                startLatch.await();

                System.out.println(name + " вступает в спор...");

                for (int i = 1; i <= maxArguments; i++) {
                    // Случайная пауза между аргументами
                    Thread.sleep((long) (Math.random() * 400 + 100));

                    // "Произносим" аргумент
                    synchronized (Main.class) {
                        lastWord = name;
                        System.out.println(name + ": Аргумент #" + i + " - Я появился(ась) первым(ой)!");

                        // С 30% шансом "устаем" и заканчиваем раньше
                        if (Math.random() < 0.3 && i > 3) {
                            System.out.println(name + ": Я устал(а) спорить, заканчиваю!");
                            break;
                        }
                    }
                }

                // Запоминаем, если этот участник сказал последнее слово
                synchronized (Main.class) {
                    if (lastWord.equals(name)) {
                        winner = name;
                    }
                }

                System.out.println(name + " завершил(а) свои аргументы.");

            } catch (InterruptedException e) {
                System.out.println(name + " был(а) прерван(а) во время спора!");
                Thread.currentThread().interrupt();
            } finally {
                // Сигнализируем о завершении
                endLatch.countDown();
            }
        }
    }
}