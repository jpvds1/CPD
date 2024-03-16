import time

def onMult(m_ar, m_br):

    pha = []
    phb = []
    phc = []

    for i in range(0, m_ar):
        for j in range(0, m_ar):
            pha.append(1.0)
    
    for i in range(0, m_br):
        for j in range(0, m_br):
            phb.append(i + 1.0)

    for i in range(0, m_ar):
        for j in range(0, m_br):
            phc.append(0.0)

    startTime = time.perf_counter()

    for i in range(0, m_ar):
        for j in range(0, m_br):
            temp = 0
            for k in range(0, m_ar):
                temp +=  pha[i * m_ar + k] * phb[k * m_br + j]
            phc.append(temp)
    
    finalTime = time.perf_counter() - startTime

    print(f"Time: {finalTime} seconds")

    for i in range (0, 1, 1):
        for j in range(0, min(10, m_br), 1):
            print(round(phc[j]), end = " ")
    print()

    return

def onMultLine(m_ar, m_br):
    
    pha = []
    phb = []
    phc = []

    for i in range(0, m_ar):
        for j in range(0, m_ar):
            pha.append(1.0)
    
    for i in range(0, m_br):
        for j in range(0, m_br):
            phb.append(i + 1.0)

    for i in range(0, m_ar):
        for j in range(0, m_br):
            phc.append(0.0)

    startTime = time.perf_counter()

    for i in range(0, m_ar):
        for j in range(0, m_br):
            for q in range(0, m_ar):
                phc[i * m_br + j] += pha[i * m_ar + q] * phb[q * m_br + j]
    
    finalTime = time.perf_counter() - startTime

    print(f"Time: {finalTime} seconds")

    for i in range (0, 1, 1):
        for j in range(0, min(10, m_br), 1):
            print(round(phc[j]), end = " ")
    print()

    return

def onMultBlock(m_ar, m_br, blockSize):
    
    pha = []
    phb = []
    phc = []

    for i in range(0, m_ar):
        for j in range(0, m_ar):
            pha.append(1.0)
            phc.append(0.0)
    
    for i in range(0, m_br):
        for j in range(0, m_br):
            phb.append(i + 1.0)

    startTime = time.perf_counter()

    for i in range(0, m_ar, blockSize):
        for j in range(0, m_ar, blockSize):
            for q in range(0, m_ar, blockSize):
                for ii in range(i, i+blockSize):
                    for jj in range(j, j+blockSize):
                        for qq in range(q, q+blockSize):
                            phc[ii * m_ar + qq] += pha[ii * m_ar + jj] * phb[jj * m_br + qq]
    
    finalTime = time.perf_counter() - startTime

    print(f"Time: {finalTime} seconds\nResult matrix:\n")

    for i in range (0, 1, 1):
        for j in range(0, min(10, m_br), 1):
            print(round(phc[j]), end = " ")
    print()

    return


def main():
    while True:
        print("1. Multiplication")
        print("2. Line Multiplication")
        print("3. Block Multiplication")
        print("Selection?: ", end = "")

        operation = int(input())

        print("Dimensions: lins=cols ? ", end="")

        lin = int(input())
        col = lin

        if operation == 1:
            onMult(lin, col)
        elif operation == 2:
            onMultLine(lin, col)
        elif operation == 3:
            print("Block size? ", end="")
            blockSize = int(input())
            onMultBlock(lin, col, blockSize)
        else:
            print("Invalid operation")


main()